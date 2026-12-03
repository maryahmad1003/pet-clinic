package com.petclinic.app.jpa.service;

import com.petclinic.app.jpa.domain.Clinique;
import com.petclinic.app.jpa.repository.CliniqueJpaRepository;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class CliniqueJpaService extends ReactiveJpaService {

    private final CliniqueJpaRepository repository;

    public CliniqueJpaService(CliniqueJpaRepository repository, TransactionTemplate transactionTemplate) {
        super(transactionTemplate);
        this.repository = repository;
    }

    public Mono<Clinique> save(Clinique clinique) {
        return blocking(() -> repository.save(clinique));
    }

    public Mono<Clinique> update(Clinique clinique) {
        return blocking(() -> repository.save(clinique));
    }

    public Mono<Clinique> partialUpdate(Clinique clinique) {
        return blocking(() ->
            repository
                .findById(clinique.getId())
                .map(existing -> {
                    if (clinique.getNom() != null) existing.setNom(clinique.getNom());
                    if (clinique.getAdresse() != null) existing.setAdresse(clinique.getAdresse());
                    if (clinique.getTelephone() != null) existing.setTelephone(clinique.getTelephone());
                    return repository.save(existing);
                })
                .orElse(null)
        );
    }

    public Flux<Clinique> searchByName(String nom, Pageable pageable) {
        return blockingList(() ->
            nom == null || nom.isBlank()
                ? content(repository.findAll(pageable))
                : content(repository.findByNomContainingIgnoreCase(nom.trim(), pageable))
        );
    }

    public Flux<Clinique> searchGlobally(String query) {
        String normalizedQuery = query == null ? "" : query.trim();
        return blockingList(() -> List.copyOf(repository.findTop5ByNomContainingIgnoreCase(normalizedQuery)));
    }

    public Mono<Long> countByName(String nom) {
        return blocking(() -> nom == null || nom.isBlank() ? repository.count() : repository.countByNomContainingIgnoreCase(nom.trim()));
    }

    public Flux<Clinique> search(String query, Pageable pageable) {
        return blockingList(() ->
            query == null || query.isBlank() ? content(repository.findAll(pageable)) : content(repository.search(query.trim(), pageable))
        );
    }

    public Mono<Long> countSearch(String query) {
        return blocking(() -> query == null || query.isBlank() ? repository.count() : repository.countSearch(query.trim()));
    }

    public Mono<Clinique> findOne(Long id) {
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
}
