package com.petclinic.app.service;

import com.petclinic.app.domain.RendezVous;
import com.petclinic.app.repository.MedecinRepository;
import com.petclinic.app.repository.RendezVousRepository;
import com.petclinic.app.web.rest.errors.BadRequestAlertException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Service Implementation for managing {@link com.petclinic.app.domain.RendezVous}.
 */
@Service
@Transactional
public class RendezVousService {

    private static final Logger LOG = LoggerFactory.getLogger(RendezVousService.class);

    private final RendezVousRepository rendezVousRepository;
    private final MedecinRepository medecinRepository;

    public RendezVousService(RendezVousRepository rendezVousRepository, MedecinRepository medecinRepository) {
        this.rendezVousRepository = rendezVousRepository;
        this.medecinRepository = medecinRepository;
    }

    /**
     * Save a rendezVous.
     *
     * @param rendezVous the entity to save.
     * @return the persisted entity.
     */
    public Mono<RendezVous> save(RendezVous rendezVous) {
        LOG.debug("Request to save RendezVous : {}", rendezVous);
        return validateAndSave(rendezVous);
    }

    /**
     * Update a rendezVous.
     *
     * @param rendezVous the entity to save.
     * @return the persisted entity.
     */
    public Mono<RendezVous> update(RendezVous rendezVous) {
        LOG.debug("Request to update RendezVous : {}", rendezVous);
        return validateAndSave(rendezVous);
    }

    /**
     * Partially update a rendezVous.
     *
     * @param rendezVous the entity to update partially.
     * @return the persisted entity.
     */
    public Mono<RendezVous> partialUpdate(RendezVous rendezVous) {
        LOG.debug("Request to partially update RendezVous : {}", rendezVous);

        return rendezVousRepository
            .findById(rendezVous.getId())
            .map(existingRendezVous -> {
                updateIfPresent(existingRendezVous::setDate, rendezVous.getDate());
                updateIfPresent(existingRendezVous::setHeure, rendezVous.getHeure());
                updateIfPresent(existingRendezVous::setMotif, rendezVous.getMotif());
                updateIfPresent(existingRendezVous::setAnimal, rendezVous.getAnimal());
                updateIfPresent(existingRendezVous::setMedecin, rendezVous.getMedecin());
                updateIfPresent(existingRendezVous::setClinique, rendezVous.getClinique());

                return existingRendezVous;
            })
            .flatMap(this::validateAndSave);
    }

    /**
     * Get all the rendezVouses.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Flux<RendezVous> findAll(Pageable pageable) {
        LOG.debug("Request to get all RendezVouses");
        return rendezVousRepository.findAllBy(pageable);
    }

    @Transactional(readOnly = true)
    public Flux<RendezVous> findAllByDate(LocalDate date, Pageable pageable) {
        LOG.debug("Request to get RendezVouses for {}", date);
        return rendezVousRepository.findAllByDate(date, pageable);
    }

    /**
     * Get all the rendezVouses with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public Flux<RendezVous> findAllWithEagerRelationships(Pageable pageable) {
        return rendezVousRepository.findAllWithEagerRelationships(pageable);
    }

    /**
     * Returns the number of rendezVouses available.
     * @return the number of entities in the database.
     *
     */
    public Mono<Long> countAll() {
        return rendezVousRepository.count();
    }

    @Transactional(readOnly = true)
    public Mono<Long> countAllByDate(LocalDate date) {
        return rendezVousRepository.countAllByDate(date);
    }

    /**
     * Get one rendezVous by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Mono<RendezVous> findOne(Long id) {
        LOG.debug("Request to get RendezVous : {}", id);
        return rendezVousRepository.findOneWithEagerRelationships(id);
    }

    /**
     * Delete the rendezVous by id.
     *
     * @param id the id of the entity.
     * @return a Mono to signal the deletion
     */
    public Mono<Void> delete(Long id) {
        LOG.debug("Request to delete RendezVous : {}", id);
        return rendezVousRepository.deleteById(id);
    }

    private <T> void updateIfPresent(Consumer<T> setter, T value) {
        if (value != null) {
            setter.accept(value);
        }
    }

    private Mono<RendezVous> validateAndSave(RendezVous rendezVous) {
        return Mono.defer(() -> {
            if (rendezVous.getDate() == null) {
                return Mono.error(new BadRequestAlertException("La date du rendez-vous est obligatoire", "rendezVous", "dateobligatoire"));
            }
            if (rendezVous.getDate().isBefore(LocalDate.now())) {
                return Mono.error(
                    new BadRequestAlertException("Un rendez-vous ne peut pas être planifié dans le passé", "rendezVous", "datepassee")
                );
            }

            Long animalId = rendezVous.getAnimalId();
            Long medecinId = rendezVous.getMedecinId();
            Long cliniqueId = rendezVous.getCliniqueId();
            if (animalId == null || medecinId == null || cliniqueId == null) {
                return Mono.error(
                    new BadRequestAlertException(
                        "Un rendez-vous doit être lié à un animal, un médecin et une clinique",
                        "rendezVous",
                        "relationsobligatoires"
                    )
                );
            }

            return medecinRepository
                .findById(medecinId)
                .switchIfEmpty(
                    Mono.error(new BadRequestAlertException("Le médecin sélectionné n'existe pas", "rendezVous", "medecinintrouvable"))
                )
                .flatMap(medecin -> {
                    if (!Objects.equals(medecin.getCliniqueId(), cliniqueId)) {
                        return Mono.error(
                            new BadRequestAlertException(
                                "La clinique doit être celle du médecin sélectionné",
                                "rendezVous",
                                "cliniquemedecin"
                            )
                        );
                    }

                    Mono<Long> conflicts =
                        rendezVous.getId() == null
                            ? rendezVousRepository.countByMedecinAndCreneau(medecinId, rendezVous.getDate(), rendezVous.getHeure())
                            : rendezVousRepository.countByMedecinAndCreneauExcludingRendezVous(
                                  medecinId,
                                  rendezVous.getDate(),
                                  rendezVous.getHeure(),
                                  rendezVous.getId()
                              );

                    return conflicts.defaultIfEmpty(0L).flatMap(count -> {
                        if (count > 0) {
                            return Mono.error(
                                new BadRequestAlertException(
                                    "Ce médecin a déjà un rendez-vous sur ce créneau",
                                    "rendezVous",
                                    "creneauindisponible"
                                )
                            );
                        }
                        return rendezVousRepository.save(rendezVous);
                    });
                })
                .onErrorMap(DuplicateKeyException.class, error ->
                    new BadRequestAlertException("Ce médecin a déjà un rendez-vous sur ce créneau", "rendezVous", "creneauindisponible")
                );
        });
    }
}
