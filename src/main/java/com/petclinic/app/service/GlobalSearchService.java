package com.petclinic.app.service;

import com.petclinic.app.domain.Animal;
import com.petclinic.app.domain.Client;
import com.petclinic.app.jpa.domain.Clinique;
import com.petclinic.app.jpa.domain.Medecin;
import com.petclinic.app.jpa.service.CliniqueJpaService;
import com.petclinic.app.jpa.service.MedecinJpaService;
import com.petclinic.app.service.dto.GlobalSearchResponse;
import com.petclinic.app.service.dto.GlobalSearchResult;
import com.petclinic.app.service.dto.GlobalSearchResult.Type;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Coordinates the reactive R2DBC and offloaded JPA searches. */
@Service
public class GlobalSearchService {

    private final ClientService clientService;
    private final AnimalService animalService;
    private final MedecinJpaService medecinService;
    private final CliniqueJpaService cliniqueService;

    public GlobalSearchService(
        ClientService clientService,
        AnimalService animalService,
        MedecinJpaService medecinService,
        CliniqueJpaService cliniqueService
    ) {
        this.clientService = clientService;
        this.animalService = animalService;
        this.medecinService = medecinService;
        this.cliniqueService = cliniqueService;
    }

    public Mono<GlobalSearchResponse> search(String query) {
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            return Mono.just(GlobalSearchResponse.empty());
        }

        Mono<List<Client>> clients = clientService.searchGlobally(normalizedQuery).collectList();
        Mono<List<Animal>> animaux = animalService.searchGlobally(normalizedQuery).collectList();
        Mono<List<Medecin>> medecins = medecinService.searchGlobally(normalizedQuery).collectList();
        Mono<List<Clinique>> cliniques = cliniqueService.searchGlobally(normalizedQuery).collectList();

        return Mono.zip(clients, animaux, medecins, cliniques).map(results ->
            new GlobalSearchResponse(
                results.getT1().stream().map(this::clientResult).toList(),
                results.getT2().stream().map(this::animalResult).toList(),
                results.getT3().stream().map(this::medecinResult).toList(),
                results.getT4().stream().map(this::cliniqueResult).toList()
            )
        );
    }

    private GlobalSearchResult clientResult(Client client) {
        return new GlobalSearchResult(client.getId(), Type.CLIENT, fullName(client.getPrenom(), client.getNom()), "Client");
    }

    private GlobalSearchResult animalResult(Animal animal) {
        return new GlobalSearchResult(animal.getId(), Type.ANIMAL, animal.getNom(), animal.getEspece());
    }

    private GlobalSearchResult medecinResult(Medecin medecin) {
        return new GlobalSearchResult(
            medecin.getId(),
            Type.MEDECIN,
            fullName(medecin.getPrenom(), medecin.getNom()),
            medecin.getSpecialite()
        );
    }

    private GlobalSearchResult cliniqueResult(Clinique clinique) {
        return new GlobalSearchResult(clinique.getId(), Type.CLINIQUE, clinique.getNom(), "Clinique");
    }

    private String fullName(String firstName, String lastName) {
        return Stream.of(firstName, lastName)
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .collect(Collectors.joining(" "));
    }
}
