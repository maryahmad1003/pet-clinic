package com.petclinic.app.web.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.petclinic.app.IntegrationTest;
import com.petclinic.app.domain.Animal;
import com.petclinic.app.domain.Client;
import com.petclinic.app.jpa.domain.Clinique;
import com.petclinic.app.jpa.domain.Medecin;
import com.petclinic.app.jpa.repository.CliniqueJpaRepository;
import com.petclinic.app.jpa.repository.MedecinJpaRepository;
import com.petclinic.app.jpa.service.MedecinJpaService;
import com.petclinic.app.repository.AnimalRepository;
import com.petclinic.app.repository.ClientRepository;
import com.petclinic.app.web.rest.dto.GlobalSearchResponse;
import com.petclinic.app.web.rest.dto.GlobalSearchResult.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;

@IntegrationTest
@AutoConfigureWebTestClient(timeout = IntegrationTest.DEFAULT_ENTITY_TIMEOUT)
@WithMockUser
class GlobalSearchResourceIT {

    private static final String SEARCH_API_URL = "/api/search";

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private MedecinJpaRepository medecinRepository;

    @Autowired
    private MedecinJpaService medecinService;

    @Autowired
    private CliniqueJpaRepository cliniqueRepository;

    @Autowired
    private WebTestClient webTestClient;

    private final List<Client> insertedClients = new ArrayList<>();
    private final List<Animal> insertedAnimals = new ArrayList<>();
    private final List<Medecin> insertedMedecins = new ArrayList<>();
    private final List<Clinique> insertedCliniques = new ArrayList<>();

    @AfterEach
    void cleanup() {
        Flux.fromIterable(insertedAnimals).concatMap(animalRepository::delete).then().block();
        Flux.fromIterable(insertedClients).concatMap(clientRepository::delete).then().block();
        medecinRepository.deleteAll(insertedMedecins);
        cliniqueRepository.deleteAll(insertedCliniques);
    }

    @Test
    void searchesAllConfiguredFieldsWithPartialCaseInsensitiveMatches() {
        Client client = saveClient("Diop", "Mamadou");
        Animal animal = saveAnimal("Mamadou", "Chat");
        Clinique clinique = saveClinique("Mamadou Health Centre");
        Medecin medecin = saveMedecin("Mamadou", "Awa", "Cardiology", "mamadou-doctor@example.test", clinique);

        GlobalSearchResponse results = search(" MAM ");
        assertThat(results.clients()).anySatisfy(result -> {
            assertThat(result.id()).isEqualTo(client.getId());
            assertThat(result.type()).isEqualTo(Type.CLIENT);
            assertThat(result.label()).isEqualTo("Mamadou Diop");
            assertThat(result.subtitle()).isEqualTo("Client");
        });
        assertThat(results.animaux()).anySatisfy(result -> {
            assertThat(result.id()).isEqualTo(animal.getId());
            assertThat(result.type()).isEqualTo(Type.ANIMAL);
            assertThat(result.label()).isEqualTo("Mamadou");
            assertThat(result.subtitle()).isEqualTo("Chat");
        });
        assertThat(results.medecins()).anySatisfy(result -> {
            assertThat(result.id()).isEqualTo(medecin.getId());
            assertThat(result.type()).isEqualTo(Type.MEDECIN);
            assertThat(result.label()).isEqualTo("Awa Mamadou");
            assertThat(result.subtitle()).isEqualTo("Cardiology");
        });
        assertThat(results.cliniques()).anySatisfy(result -> {
            assertThat(result.id()).isEqualTo(clinique.getId());
            assertThat(result.type()).isEqualTo(Type.CLINIQUE);
            assertThat(result.label()).isEqualTo("Mamadou Health Centre");
        });

        assertThat(search("Diop").clients()).extracting("label").contains("Mamadou Diop");
        assertThat(search("Chat").animaux()).extracting("label").contains("Mamadou");
        assertThat(search("Awa").medecins()).extracting("label").contains("Awa Mamadou");
        assertThat(search("cardio").medecins()).extracting("subtitle").contains("Cardiology");
        assertThat(search("Health").cliniques()).extracting("label").contains("Mamadou Health Centre");
        assertEmpty(search("mamadou-doctor@example.test"));
        assertEmpty(search("123 Global Search Avenue"));
    }

    @Test
    void returnsEmptyCategoriesWhenNoResultsMatch() {
        GlobalSearchResponse results = search("NoSuchPetClinicEntity");

        assertThat(results.clients()).isEmpty();
        assertThat(results.animaux()).isEmpty();
        assertThat(results.medecins()).isEmpty();
        assertThat(results.cliniques()).isEmpty();
    }

    @Test
    void absentOrBlankQueryReturnsEmptyCategories() {
        saveClient("EmptyQueryGuard", "Owner");

        GlobalSearchResponse absentQuery = webTestClient
            .get()
            .uri(SEARCH_API_URL)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(GlobalSearchResponse.class)
            .returnResult()
            .getResponseBody();

        assertEmpty(absentQuery);
        assertEmpty(search("   "));
    }

    @Test
    void limitsEveryCategoryToFiveResults() {
        String prefix = "GlobalCap" + UUID.randomUUID();
        Clinique cliniqueForMedecins = saveClinique(prefix + " Medical Centre");
        for (int index = 0; index < 6; index++) {
            saveClient(prefix + "Client" + index, "Owner");
            saveAnimal(prefix + "Animal" + index, "Species" + index);
            saveClinique(prefix + "Clinic" + index);
            saveMedecin(
                prefix + "Doctor" + index,
                "Doctor",
                prefix + "Specialty",
                prefix + "-" + index + "@example.test",
                cliniqueForMedecins
            );
        }

        GlobalSearchResponse results = search(prefix);

        assertThat(results.clients()).hasSize(5);
        assertThat(results.animaux()).hasSize(5);
        assertThat(results.medecins()).hasSize(5);
        assertThat(results.cliniques()).hasSize(5);
    }

    private GlobalSearchResponse search(String query) {
        return webTestClient
            .get()
            .uri(uriBuilder -> uriBuilder.path(SEARCH_API_URL).queryParam("query", query).build())
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(GlobalSearchResponse.class)
            .returnResult()
            .getResponseBody();
    }

    private Client saveClient(String nom, String prenom) {
        Client saved = clientRepository.save(new Client().nom(nom).prenom(prenom)).block();
        insertedClients.add(saved);
        return saved;
    }

    private Animal saveAnimal(String nom, String espece) {
        Animal saved = animalRepository.save(new Animal().nom(nom).espece(espece)).block();
        insertedAnimals.add(saved);
        return saved;
    }

    private Clinique saveClinique(String nom) {
        Clinique clinique = new Clinique();
        clinique.setNom(nom);
        clinique.setAdresse("123 Global Search Avenue");
        Clinique saved = cliniqueRepository.save(clinique);
        insertedCliniques.add(saved);
        return saved;
    }

    private Medecin saveMedecin(String nom, String prenom, String specialite, String email, Clinique clinique) {
        Medecin medecin = new Medecin();
        medecin.setNom(nom);
        medecin.setPrenom(prenom);
        medecin.setSpecialite(specialite);
        medecin.setEmail(email);
        medecin.setClinique(clinique);
        Medecin saved = medecinService.save(medecin).block();
        insertedMedecins.add(saved);
        return saved;
    }

    private void assertEmpty(GlobalSearchResponse response) {
        assertThat(response.clients()).isEmpty();
        assertThat(response.animaux()).isEmpty();
        assertThat(response.medecins()).isEmpty();
        assertThat(response.cliniques()).isEmpty();
    }
}
