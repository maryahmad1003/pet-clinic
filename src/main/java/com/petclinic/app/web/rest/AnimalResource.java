package com.petclinic.app.web.rest;

import com.petclinic.app.domain.Animal;
import com.petclinic.app.repository.AnimalRepository;
import com.petclinic.app.service.AnimalService;
import com.petclinic.app.web.rest.errors.BadRequestAlertException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.ForwardedHeaderUtils;
import reactor.core.publisher.Mono;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.reactive.ResponseUtil;

/**
 * REST controller for managing {@link com.petclinic.app.domain.Animal}.
 */
@RestController
@RequestMapping("/api/animals")
public class AnimalResource {

    private static final Logger LOG = LoggerFactory.getLogger(AnimalResource.class);

    private static final String ENTITY_NAME = "animal";

    @Value("${jhipster.clientApp.name:petclinic}")
    private String applicationName;

    private final AnimalService animalService;

    private final AnimalRepository animalRepository;

    public AnimalResource(AnimalService animalService, AnimalRepository animalRepository) {
        this.animalService = animalService;
        this.animalRepository = animalRepository;
    }

    /**
     * {@code POST  /animals} : Create a new animal.
     *
     * @param animal the animal to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new animal, or with status {@code 400 (Bad Request)} if the animal already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public Mono<ResponseEntity<Animal>> createAnimal(@Valid @RequestBody Animal animal) throws URISyntaxException {
        LOG.debug("REST request to save Animal : {}", animal);
        if (animal.getId() != null) {
            throw new BadRequestAlertException("A new animal cannot already have an ID", ENTITY_NAME, "idexists");
        }
        return animalService.save(animal).map(result -> {
            try {
                return ResponseEntity.created(new URI("/api/animals/" + result.getId()))
                    .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, result.getId().toString()))
                    .body(result);
            } catch (URISyntaxException e) {
                throw new RuntimeException(e);
            }
        });
    }

    /**
     * {@code PUT  /animals/:id} : Updates an existing animal.
     *
     * @param id the id of the animal to save.
     * @param animal the animal to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated animal,
     * or with status {@code 400 (Bad Request)} if the animal is not valid,
     * or with status {@code 500 (Internal Server Error)} if the animal couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public Mono<ResponseEntity<Animal>> updateAnimal(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody Animal animal
    ) throws URISyntaxException {
        LOG.debug("REST request to update Animal : {}, {}", id, animal);
        if (animal.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, animal.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        return animalRepository.existsById(id).flatMap(exists -> {
            if (!exists) {
                return Mono.error(new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound"));
            }

            return animalService
                .update(animal)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND)))
                .map(result ->
                    ResponseEntity.ok()
                        .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, result.getId().toString()))
                        .body(result)
                );
        });
    }

    /**
     * {@code PATCH  /animals/:id} : Partial updates given fields of an existing animal, field will ignore if it is null
     *
     * @param id the id of the animal to save.
     * @param animal the animal to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated animal,
     * or with status {@code 400 (Bad Request)} if the animal is not valid,
     * or with status {@code 404 (Not Found)} if the animal is not found,
     * or with status {@code 500 (Internal Server Error)} if the animal couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public Mono<ResponseEntity<Animal>> partialUpdateAnimal(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody Animal animal
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update Animal : {}, {}", id, animal);
        if (animal.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, animal.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        return animalRepository.existsById(id).flatMap(exists -> {
            if (!exists) {
                return Mono.error(new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound"));
            }

            Mono<Animal> result = animalService.partialUpdate(animal);

            return result.switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND))).map(res ->
                ResponseEntity.ok()
                    .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, res.getId().toString()))
                    .body(res)
            );
        });
    }

    /**
     * {@code GET  /animals} : get all the Animals.
     *
     * @param pageable the pagination information.
     * @param request a {@link ServerHttpRequest} request.
     * @param eagerload flag to eager load entities from relationships (This is applicable for many-to-many).
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Animals in body.
     */
    @GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<List<Animal>>> getAllAnimals(
        @org.springdoc.core.annotations.ParameterObject Pageable pageable,
        ServerHttpRequest request,
        @RequestParam(name = "eagerload", required = false, defaultValue = "true") boolean eagerload,
        @RequestParam(name = "espece", required = false) String espece,
        @RequestParam(name = "q", required = false) String query
    ) {
        LOG.debug("REST request to get a page of Animals");
        String normalizedEspece = espece == null ? "" : espece.trim();
        String normalizedQuery = query == null ? "" : query.trim();
        boolean hasGlobalQuery = !normalizedQuery.isEmpty();
        boolean filterByEspece = !normalizedEspece.isEmpty();
        Mono<Long> count = hasGlobalQuery
            ? animalService.countSearch(normalizedQuery)
            : filterByEspece
              ? animalService.countByEspece(normalizedEspece)
              : animalService.countAll();
        Mono<List<Animal>> animals = (
            hasGlobalQuery
                ? animalService.search(normalizedQuery, pageable)
                : filterByEspece
                  ? animalService.findByEspece(normalizedEspece, pageable)
                  : animalService.findAll(pageable)
        ).collectList();

        return count.zipWith(animals).map(countWithEntities ->
            ResponseEntity.ok()
                .headers(
                    PaginationUtil.generatePaginationHttpHeaders(
                        ForwardedHeaderUtils.adaptFromForwardedHeaders(request.getURI(), request.getHeaders()),
                        new PageImpl<>(countWithEntities.getT2(), pageable, countWithEntities.getT1())
                    )
                )
                .body(countWithEntities.getT2())
        );
    }

    /**
     * {@code GET /animals/by-client/:clientId} : get the animals associated with a client.
     *
     * @param clientId the identifier of the client.
     * @return the list of associated animals, or an empty list if none are associated.
     */
    @GetMapping(value = "/by-client/{clientId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<List<Animal>>> getAnimalsByClient(@PathVariable("clientId") Long clientId) {
        LOG.debug("REST request to get Animals for Client : {}", clientId);
        return animalService.findByClient(clientId).collectList().map(ResponseEntity::ok);
    }

    /**
     * {@code GET  /animals/:id} : get the "id" animal.
     *
     * @param id the id of the animal to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the animal, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public Mono<ResponseEntity<Animal>> getAnimal(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Animal : {}", id);
        Mono<Animal> animal = animalService.findOne(id);
        return ResponseUtil.wrapOrNotFound(animal);
    }

    /**
     * {@code DELETE  /animals/:id} : delete the "id" animal.
     *
     * @param id the id of the animal to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> deleteAnimal(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Animal : {}", id);
        return animalService
            .delete(id)

            .then(
                Mono.just(
                    ResponseEntity.noContent()
                        .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
                        .build()
                )
            );
    }
}
