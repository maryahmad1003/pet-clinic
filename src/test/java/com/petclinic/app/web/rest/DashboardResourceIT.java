package com.petclinic.app.web.rest;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petclinic.app.IntegrationTest;
import com.petclinic.app.domain.Animal;
import com.petclinic.app.domain.Clinique;
import com.petclinic.app.domain.Medecin;
import com.petclinic.app.domain.RendezVous;
import com.petclinic.app.repository.AnimalRepository;
import com.petclinic.app.repository.CliniqueRepository;
import com.petclinic.app.repository.MedecinRepository;
import com.petclinic.app.repository.RendezVousRepository;
import com.petclinic.app.service.AnimalService;
import com.petclinic.app.service.RendezVousService;
import com.petclinic.app.web.rest.dto.DashboardAnimalCountResponse;
import com.petclinic.app.web.rest.dto.DashboardAppointmentCountResponse;
import java.time.LocalDate;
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
import reactor.core.publisher.Mono;

@IntegrationTest
@AutoConfigureWebTestClient(timeout = IntegrationTest.DEFAULT_ENTITY_TIMEOUT)
@WithMockUser
class DashboardResourceIT {

    private static final String ANIMAL_COUNT_URL = "/api/dashboard/animals/count";
    private static final String TODAY_APPOINTMENT_COUNT_URL = "/api/dashboard/appointments/today";

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private RendezVousRepository rendezVousRepository;

    @Autowired
    private CliniqueRepository cliniqueRepository;

    @Autowired
    private MedecinRepository medecinRepository;

    @Autowired
    private WebTestClient webTestClient;

    private final List<Animal> insertedAnimals = new ArrayList<>();
    private final List<RendezVous> insertedAppointments = new ArrayList<>();
    private Clinique appointmentClinic;
    private Medecin appointmentDoctor;
    private Animal appointmentAnimal;

    @AfterEach
    void cleanup() {
        Flux.fromIterable(insertedAppointments).concatMap(rendezVousRepository::delete).then().block();
        insertedAppointments.clear();
        Flux.fromIterable(insertedAnimals).concatMap(animalRepository::delete).then().block();
        insertedAnimals.clear();
        if (appointmentDoctor != null) {
            medecinRepository.delete(appointmentDoctor).block();
            appointmentDoctor = null;
        }
        if (appointmentClinic != null) {
            cliniqueRepository.delete(appointmentClinic).block();
            appointmentClinic = null;
        }
        appointmentAnimal = null;
    }

    @Test
    void returnsZeroWhenNoAnimalsAreRegistered() {
        AnimalService animalService = mock(AnimalService.class);
        RendezVousService rendezVousService = mock(RendezVousService.class);
        when(animalService.countAll()).thenReturn(Mono.just(0L));
        WebTestClient isolatedWebTestClient = WebTestClient.bindToController(
            new DashboardResource(animalService, rendezVousService)
        ).build();

        isolatedWebTestClient
            .get()
            .uri(ANIMAL_COUNT_URL)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .json("{\"totalAnimals\":0}", true);
    }

    @Test
    void returnsZeroWhenNoAppointmentsAreScheduledToday() {
        RendezVousService rendezVousService = mock(RendezVousService.class);
        when(rendezVousService.countAllByDate(LocalDate.now())).thenReturn(Mono.just(0L));
        WebTestClient isolatedWebTestClient = WebTestClient.bindToController(
            new DashboardResource(mock(AnimalService.class), rendezVousService)
        ).build();

        isolatedWebTestClient
            .get()
            .uri(TODAY_APPOINTMENT_COUNT_URL)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .json("{\"totalAppointments\":0}", true);
    }

    @Test
    void returnsTheNumberOfAppointmentsScheduledToday() {
        long initialCount = getTodayAppointmentCount();
        appointmentClinic = cliniqueRepository
            .save(new Clinique().nom("Dashboard clinic " + UUID.randomUUID()).adresse("1 rue des tests"))
            .block();
        appointmentDoctor = medecinRepository
            .save(
                new Medecin()
                    .nom("Dashboard")
                    .prenom("Doctor")
                    .specialite("Generaliste")
                    .email("dashboard-" + UUID.randomUUID() + "@example.test")
                    .clinique(appointmentClinic)
            )
            .block();
        appointmentAnimal = saveAnimal("Chat");
        saveAppointment("09:00");
        saveAppointment("10:00");

        webTestClient
            .get()
            .uri(TODAY_APPOINTMENT_COUNT_URL)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .json("{\"totalAppointments\":" + (initialCount + 2) + "}", true);
    }

    @Test
    void returnsTheTotalNumberOfAnimalsWithTheExpectedJsonContract() {
        long initialCount = getTotalAnimalCount();
        saveAnimal("Chat");
        saveAnimal("Chien");

        webTestClient
            .get()
            .uri(ANIMAL_COUNT_URL)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .json("{\"totalAnimals\":" + (initialCount + 2) + "}", true);
    }

    private long getTotalAnimalCount() {
        return webTestClient
            .get()
            .uri(ANIMAL_COUNT_URL)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(DashboardAnimalCountResponse.class)
            .returnResult()
            .getResponseBody()
            .totalAnimals();
    }

    private Animal saveAnimal(String species) {
        Animal saved = animalRepository.save(new Animal().nom("Dashboard-" + UUID.randomUUID()).espece(species)).block();
        insertedAnimals.add(saved);
        return saved;
    }

    private long getTodayAppointmentCount() {
        return webTestClient
            .get()
            .uri(TODAY_APPOINTMENT_COUNT_URL)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(DashboardAppointmentCountResponse.class)
            .returnResult()
            .getResponseBody()
            .totalAppointments();
    }

    private void saveAppointment(String hour) {
        RendezVous saved = rendezVousRepository
            .save(
                new RendezVous()
                    .date(LocalDate.now())
                    .heure(hour)
                    .motif("Dashboard test appointment")
                    .animal(appointmentAnimal)
                    .medecin(appointmentDoctor)
                    .clinique(appointmentClinic)
            )
            .block();
        insertedAppointments.add(saved);
    }
}
