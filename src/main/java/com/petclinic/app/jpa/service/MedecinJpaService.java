package com.petclinic.app.jpa.service;

import com.petclinic.app.jpa.domain.Clinique;
import com.petclinic.app.jpa.domain.Medecin;
import com.petclinic.app.jpa.repository.CliniqueJpaRepository;
import com.petclinic.app.jpa.repository.MedecinJpaRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class MedecinJpaService extends ReactiveJpaService {

    private final MedecinJpaRepository repository;
    private final CliniqueJpaRepository cliniqueRepository;

    public MedecinJpaService(
        MedecinJpaRepository repository,
        CliniqueJpaRepository cliniqueRepository,
        TransactionTemplate transactionTemplate
    ) {
        super(transactionTemplate);
        this.repository = repository;
        this.cliniqueRepository = cliniqueRepository;
    }

    public Mono<Medecin> save(Medecin medecin) {
        return blocking(() -> repository.save(withManagedClinique(medecin)));
    }

    public Mono<Medecin> update(Medecin medecin) {
        return blocking(() -> repository.save(withManagedClinique(medecin)));
    }

    public Mono<Medecin> partialUpdate(Medecin medecin) {
        return blocking(() ->
            repository
                .findById(medecin.getId())
                .map(existing -> {
                    if (medecin.getNom() != null) existing.setNom(medecin.getNom());
                    if (medecin.getPrenom() != null) existing.setPrenom(medecin.getPrenom());
                    if (medecin.getSpecialite() != null) existing.setSpecialite(medecin.getSpecialite());
                    if (medecin.getEmail() != null) existing.setEmail(medecin.getEmail());
                    if (medecin.getClinique() != null) existing.setClinique(withManagedClinique(medecin).getClinique());
                    return repository.save(existing);
                })
                .orElse(null)
        );
    }

    public Flux<Medecin> search(String nom, Long cliniqueId, String specialite, String query, Pageable pageable) {
        return blockingList(() ->
            repository.search(normalize(nom), cliniqueId, normalize(specialite), normalize(query), pageable).getContent()
        );
    }

    public Flux<Medecin> searchGlobally(String query) {
        String normalizedQuery = normalize(query);
        return blockingList(() ->
            repository.findTop5ByNomContainingIgnoreCaseOrPrenomContainingIgnoreCaseOrSpecialiteContainingIgnoreCase(
                normalizedQuery,
                normalizedQuery,
                normalizedQuery
            )
        );
    }

    public Mono<Long> countSearchResults(String nom, Long cliniqueId, String specialite, String query) {
        return blocking(() -> repository.countSearch(normalize(nom), cliniqueId, normalize(specialite), normalize(query)));
    }

    public Mono<Medecin> findOne(Long id) {
        return blocking(() -> repository.findById(id).orElse(null));
    }

    public Mono<Boolean> existsById(Long id) {
        return blocking(() -> repository.existsById(id));
    }

    public Mono<Void> delete(Long id) {
        return blocking(() -> {
            repository.deleteById(id);
            return Boolean.TRUE;
        }).then();
    }

    private Medecin withManagedClinique(Medecin medecin) {
        Clinique clinique = medecin.getClinique();
        if (clinique != null) {
            if (clinique.getId() == null) {
                throw new EntityNotFoundException("La clinique doit avoir un identifiant valide.");
            }
            medecin.setClinique(
                cliniqueRepository.findById(clinique.getId()).orElseThrow(() -> new EntityNotFoundException("Clinique introuvable."))
            );
        }
        return medecin;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
