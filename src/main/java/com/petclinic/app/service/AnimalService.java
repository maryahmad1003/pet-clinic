package com.petclinic.app.service;

import com.petclinic.app.domain.Animal;
import com.petclinic.app.repository.AnimalRepository;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Service Implementation for managing {@link com.petclinic.app.domain.Animal}.
 */
@Service
@Transactional
public class AnimalService {

    private static final Logger LOG = LoggerFactory.getLogger(AnimalService.class);

    private final AnimalRepository animalRepository;

    public AnimalService(AnimalRepository animalRepository) {
        this.animalRepository = animalRepository;
    }

    /**
     * Save a animal.
     *
     * @param animal the entity to save.
     * @return the persisted entity.
     */
    public Mono<Animal> save(Animal animal) {
        LOG.debug("Request to save Animal : {}", animal);
        return animalRepository.save(animal);
    }

    /**
     * Update a animal.
     *
     * @param animal the entity to save.
     * @return the persisted entity.
     */
    public Mono<Animal> update(Animal animal) {
        LOG.debug("Request to update Animal : {}", animal);
        return animalRepository.save(animal);
    }

    /**
     * Partially update a animal.
     *
     * @param animal the entity to update partially.
     * @return the persisted entity.
     */
    public Mono<Animal> partialUpdate(Animal animal) {
        LOG.debug("Request to partially update Animal : {}", animal);

        return animalRepository
            .findById(animal.getId())
            .map(existingAnimal -> {
                updateIfPresent(existingAnimal::setNom, animal.getNom());
                updateIfPresent(existingAnimal::setEspece, animal.getEspece());
                updateIfPresent(existingAnimal::setDateNaissance, animal.getDateNaissance());
                updateIfPresent(existingAnimal::setPoids, animal.getPoids());

                return existingAnimal;
            })
            .flatMap(animalRepository::save);
    }

    /**
     * Get all the animals.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Flux<Animal> findAll(Pageable pageable) {
        LOG.debug("Request to get all Animals");
        return animalRepository.findAllBy(pageable);
    }

    /**
     * Get animals matching an exact species, ignoring case.
     *
     * @param espece the species to match.
     * @param pageable the pagination information.
     * @return the matching animals for the requested page.
     */
    @Transactional(readOnly = true)
    public Flux<Animal> findByEspece(String espece, Pageable pageable) {
        LOG.debug("Request to get Animals by species : {}", espece);
        return animalRepository.findByEspeceIgnoreCase(espece, pageable);
    }

    /**
     * Search up to five animals by name or species.
     *
     * @param query the partial search term.
     * @return matching animals, limited by the repository query.
     */
    @Transactional(readOnly = true)
    public Flux<Animal> searchGlobally(String query) {
        return animalRepository.findTop5ByNomContainingIgnoreCaseOrEspeceContainingIgnoreCase(query, query);
    }

    /**
     * Count animals matching an exact species, ignoring case.
     *
     * @param espece the species to match.
     * @return the number of matching animals.
     */
    @Transactional(readOnly = true)
    public Mono<Long> countByEspece(String espece) {
        return animalRepository.countByEspeceIgnoreCase(espece);
    }

    @Transactional(readOnly = true)
    public Flux<Animal> search(String query, Pageable pageable) {
        return animalRepository.findByNomContainingIgnoreCaseOrEspeceContainingIgnoreCase(query, query, pageable);
    }

    @Transactional(readOnly = true)
    public Mono<Long> countSearch(String query) {
        return animalRepository.countByNomContainingIgnoreCaseOrEspeceContainingIgnoreCase(query, query);
    }

    /**
     * Get all animals belonging to a client.
     *
     * @param clientId the identifier of the client.
     * @return the animals associated with the client.
     */
    @Transactional(readOnly = true)
    public Flux<Animal> findByClient(Long clientId) {
        LOG.debug("Request to get Animals for Client : {}", clientId);
        return animalRepository.findByClient(clientId);
    }

    /**
     * Get all the animals with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public Flux<Animal> findAllWithEagerRelationships(Pageable pageable) {
        return animalRepository.findAllWithEagerRelationships(pageable);
    }

    /**
     * Returns the number of animals available.
     * @return the number of entities in the database.
     *
     */
    public Mono<Long> countAll() {
        return animalRepository.count();
    }

    /**
     * Get one animal by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Mono<Animal> findOne(Long id) {
        LOG.debug("Request to get Animal : {}", id);
        return animalRepository.findOneWithEagerRelationships(id);
    }

    /**
     * Delete the animal by id.
     *
     * @param id the id of the entity.
     * @return a Mono to signal the deletion
     */
    public Mono<Void> delete(Long id) {
        LOG.debug("Request to delete Animal : {}", id);
        return animalRepository.deleteById(id);
    }

    private <T> void updateIfPresent(Consumer<T> setter, T value) {
        if (value != null) {
            setter.accept(value);
        }
    }
}
