package com.petclinic.app.web.rest;

import static com.petclinic.app.domain.RendezVousAsserts.*;
import static com.petclinic.app.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.*;

import com.petclinic.app.IntegrationTest;
import com.petclinic.app.domain.Animal;
import com.petclinic.app.domain.Clinique;
import com.petclinic.app.domain.Medecin;
import com.petclinic.app.domain.RendezVous;
import com.petclinic.app.repository.AnimalRepository;
import com.petclinic.app.repository.CliniqueRepository;
import com.petclinic.app.repository.MedecinRepository;
import com.petclinic.app.repository.RendezVousRepository;
import com.petclinic.app.service.RendezVousService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

/**
 * Integration tests for the {@link RendezVousResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureWebTestClient(timeout = IntegrationTest.DEFAULT_ENTITY_TIMEOUT)
@WithMockUser
class RendezVousResourceIT {

    private static final LocalDate DEFAULT_DATE = LocalDate.now().plusDays(1);
    private static final LocalDate UPDATED_DATE = LocalDate.now().plusDays(2);

    private static final String DEFAULT_HEURE = "10:04";
    private static final String UPDATED_HEURE = "13:43";

    private static final String DEFAULT_MOTIF = "AAAAAAAAAA";
    private static final String UPDATED_MOTIF = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/rendez-vous";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private RendezVousRepository rendezVousRepository;

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private MedecinRepository medecinRepository;

    @Autowired
    private CliniqueRepository cliniqueRepository;

    @Mock
    private RendezVousRepository rendezVousRepositoryMock;

    @Mock
    private RendezVousService rendezVousServiceMock;

    @Autowired
    private WebTestClient webTestClient;

    private final List<Long> createdRendezVousIds = new ArrayList<>();

    private RendezVous rendezVous;

    private RendezVous insertedRendezVous;

    private Animal testAnimal;

    private Medecin testMedecin;

    private Medecin additionalMedecin;

    private Clinique testClinique;

    private Clinique additionalClinique;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static RendezVous createEntity() {
        return new RendezVous().date(DEFAULT_DATE).heure(DEFAULT_HEURE).motif(DEFAULT_MOTIF);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static RendezVous createUpdatedEntity() {
        return new RendezVous().date(UPDATED_DATE).heure(UPDATED_HEURE).motif(UPDATED_MOTIF);
    }

    @BeforeEach
    void initTest() {
        testClinique = cliniqueRepository.save(new Clinique().nom("Clinique de test").adresse("1 rue des tests")).block();
        testMedecin = medecinRepository
            .save(
                new Medecin()
                    .nom("Martin")
                    .prenom("Aline")
                    .specialite("Généraliste")
                    .email("rendez-vous-test@example.test")
                    .clinique(testClinique)
            )
            .block();
        testAnimal = animalRepository.save(new Animal().nom("Milo").espece("Chat")).block();
        rendezVous = createEntity().animal(testAnimal).medecin(testMedecin).clinique(testClinique);
    }

    @AfterEach
    void cleanup() {
        for (Long id : createdRendezVousIds) {
            rendezVousRepository.deleteById(id).block();
        }
        createdRendezVousIds.clear();
        if (testAnimal != null) {
            animalRepository.deleteById(testAnimal.getId()).block();
            testAnimal = null;
        }
        if (testMedecin != null) {
            medecinRepository.deleteById(testMedecin.getId()).block();
            testMedecin = null;
        }
        if (additionalMedecin != null) {
            medecinRepository.deleteById(additionalMedecin.getId()).block();
            additionalMedecin = null;
        }
        if (additionalClinique != null) {
            cliniqueRepository.deleteById(additionalClinique.getId()).block();
            additionalClinique = null;
        }
        if (testClinique != null) {
            cliniqueRepository.deleteById(testClinique.getId()).block();
            testClinique = null;
        }
    }

    @Test
    void createRendezVous() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the RendezVous
        var returnedRendezVous = webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(RendezVous.class)
            .returnResult()
            .getResponseBody();

        // Validate the RendezVous in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        assertRendezVousUpdatableFieldsEquals(returnedRendezVous, getPersistedRendezVous(returnedRendezVous));

        insertedRendezVous = trackCreatedRendezVous(returnedRendezVous);
    }

    @Test
    void createRendezVousInThePastIsRejected() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        rendezVous.setDate(LocalDate.now().minusDays(1));

        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest()
            .expectBody()
            .jsonPath("$.message")
            .isEqualTo("error.datepassee");

        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    void createRendezVousWithInvalidHourIsRejected() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        rendezVous.setHeure("25:61");

        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    void createRendezVousWithoutAnimalIsRejected() throws Exception {
        rendezVous.setAnimal(null);
        assertCreationRejectedAfter(rendezVous);
    }

    @Test
    void createRendezVousWithoutDoctorIsRejected() throws Exception {
        rendezVous.setMedecin(null);
        assertCreationRejectedAfter(rendezVous);
    }

    @Test
    void createRendezVousWithoutClinicIsRejected() throws Exception {
        rendezVous.setClinique(null);
        assertCreationRejectedAfter(rendezVous);
    }

    @Test
    void createRendezVousWithUnknownAnimalIsRejected() throws Exception {
        rendezVous.setAnimal(new Animal().id(Long.MAX_VALUE));
        assertCreationRejectedAfter(rendezVous);
    }

    @Test
    void createRendezVousWithUnknownDoctorIsRejected() throws Exception {
        rendezVous.setMedecin(new Medecin().id(Long.MAX_VALUE));
        assertCreationRejectedAfter(rendezVous);
    }

    @Test
    void createRendezVousWithUnknownClinicIsRejected() throws Exception {
        rendezVous.setClinique(new Clinique().id(Long.MAX_VALUE));
        assertCreationRejectedAfter(rendezVous);
    }

    @Test
    void createRendezVousWithClinicFromAnotherDoctorIsRejected() throws Exception {
        additionalClinique = cliniqueRepository.save(new Clinique().nom("Autre clinique").adresse("2 rue des tests")).block();

        rendezVous.setClinique(additionalClinique);
        assertCreationRejectedAfter(rendezVous);
    }

    @Test
    void differentDoctorsCanBeBookedForTheSameDateAndHour() throws Exception {
        additionalMedecin = medecinRepository
            .save(
                new Medecin()
                    .nom("Durand")
                    .prenom("Claire")
                    .specialite("Dermatologie")
                    .email("rendez-vous-test-second@example.test")
                    .clinique(testClinique)
            )
            .block();

        insertedRendezVous = trackCreatedRendezVous(createThroughApi(rendezVous));
        RendezVous secondAppointment = createEntity().animal(testAnimal).medecin(additionalMedecin).clinique(testClinique);
        trackCreatedRendezVous(createThroughApi(secondAppointment));
    }

    @Test
    void createRendezVousForAlreadyBookedDoctorAndSlotIsRejected() throws Exception {
        insertedRendezVous = saveRendezVous(rendezVous);
        long databaseSizeBeforeCreate = getRepositoryCount();
        RendezVous duplicate = createEntity().animal(testAnimal).medecin(testMedecin).clinique(testClinique);

        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(duplicate))
            .exchange()
            .expectStatus()
            .isBadRequest()
            .expectBody()
            .jsonPath("$.message")
            .isEqualTo("error.creneauindisponible");

        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    void createRendezVousWithExistingId() throws Exception {
        // Create the RendezVous with an existing ID
        rendezVous.setId(1L);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    void checkDateIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        rendezVous.setDate(null);

        // Create the RendezVous, which fails.

        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    void checkHeureIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        rendezVous.setHeure(null);

        // Create the RendezVous, which fails.

        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    void checkMotifIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        rendezVous.setMotif(null);

        // Create the RendezVous, which fails.

        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    void getAllRendezVouses() {
        // Initialize the database
        insertedRendezVous = saveRendezVous(rendezVous);

        // Get all the rendezVousList
        webTestClient
            .get()
            .uri(ENTITY_API_URL + "?sort=id,desc")
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .contentType(MediaType.APPLICATION_JSON)
            .expectBody()
            .jsonPath("$.[*].id")
            .value(hasItem(rendezVous.getId().intValue()))
            .jsonPath("$.[*].date")
            .value(hasItem(DEFAULT_DATE.toString()))
            .jsonPath("$.[*].heure")
            .value(hasItem(DEFAULT_HEURE))
            .jsonPath("$.[*].motif")
            .value(hasItem(DEFAULT_MOTIF));
    }

    @Test
    void getRendezVousesForOneDay() {
        insertedRendezVous = saveRendezVous(rendezVous);

        webTestClient
            .get()
            .uri(ENTITY_API_URL + "?date=" + DEFAULT_DATE)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.[*].id")
            .value(hasItem(insertedRendezVous.getId().intValue()))
            .jsonPath("$.[*].date")
            .value(hasItem(DEFAULT_DATE.toString()));
    }

    @Test
    void getRendezVousesForOneDayCanSortByRelatedAnimalName() {
        insertedRendezVous = saveRendezVous(rendezVous);

        webTestClient
            .get()
            .uri(uriBuilder ->
                uriBuilder
                    .path(ENTITY_API_URL)
                    .queryParam("date", DEFAULT_DATE)
                    .queryParam("page", 0)
                    .queryParam("size", 20)
                    .queryParam("sort", "animal.nom,asc")
                    .build()
            )
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .value("X-Total-Count", value -> assertThat(value).isEqualTo("1"))
            .expectBody()
            .jsonPath("$[0].id")
            .isEqualTo(insertedRendezVous.getId().intValue());
    }

    @SuppressWarnings({ "unchecked" })
    void getAllRendezVousesWithEagerRelationshipsIsEnabled() {
        when(rendezVousServiceMock.findAllWithEagerRelationships(any())).thenReturn(Flux.empty());

        webTestClient
            .get()
            .uri(ENTITY_API_URL + "?eagerload=true")
            .exchange()
            .expectStatus()
            .isOk();

        verify(rendezVousServiceMock, times(1)).findAllWithEagerRelationships(any());
    }

    @SuppressWarnings({ "unchecked" })
    void getAllRendezVousesWithEagerRelationshipsIsNotEnabled() {
        when(rendezVousServiceMock.findAllWithEagerRelationships(any())).thenReturn(Flux.empty());

        webTestClient
            .get()
            .uri(ENTITY_API_URL + "?eagerload=false")
            .exchange()
            .expectStatus()
            .isOk();
        verify(rendezVousRepositoryMock, times(1)).findAllWithEagerRelationships(any());
    }

    @Test
    void getRendezVous() {
        // Initialize the database
        insertedRendezVous = saveRendezVous(rendezVous);

        // Get the rendezVous
        webTestClient
            .get()
            .uri(ENTITY_API_URL_ID, rendezVous.getId())
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .contentType(MediaType.APPLICATION_JSON)
            .expectBody()
            .jsonPath("$.id")
            .value(is(rendezVous.getId().intValue()))
            .jsonPath("$.date")
            .value(is(DEFAULT_DATE.toString()))
            .jsonPath("$.heure")
            .value(is(DEFAULT_HEURE))
            .jsonPath("$.motif")
            .value(is(DEFAULT_MOTIF));
    }

    @Test
    void getNonExistingRendezVous() {
        // Get the rendezVous
        webTestClient
            .get()
            .uri(ENTITY_API_URL_ID, Long.MAX_VALUE)
            .accept(MediaType.APPLICATION_PROBLEM_JSON)
            .exchange()
            .expectStatus()
            .isNotFound();
    }

    @Test
    void putExistingRendezVous() throws Exception {
        // Initialize the database
        insertedRendezVous = saveRendezVous(rendezVous);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the rendezVous
        RendezVous updatedRendezVous = rendezVousRepository.findById(rendezVous.getId()).block();
        updatedRendezVous.date(UPDATED_DATE).heure(UPDATED_HEURE).motif(UPDATED_MOTIF);

        webTestClient
            .put()
            .uri(ENTITY_API_URL_ID, updatedRendezVous.getId())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(updatedRendezVous))
            .exchange()
            .expectStatus()
            .isOk();

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedRendezVousToMatchAllProperties(updatedRendezVous);
    }

    @Test
    void putExistingRendezVousIntoOccupiedSlotIsRejected() throws Exception {
        insertedRendezVous = saveRendezVous(rendezVous);
        saveRendezVous(
            createEntity().date(UPDATED_DATE).heure(UPDATED_HEURE).animal(testAnimal).medecin(testMedecin).clinique(testClinique)
        );
        RendezVous update = rendezVousRepository.findById(insertedRendezVous.getId()).block();
        update.date(UPDATED_DATE).heure(UPDATED_HEURE);

        webTestClient
            .put()
            .uri(ENTITY_API_URL_ID, update.getId())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(update))
            .exchange()
            .expectStatus()
            .isBadRequest();
    }

    @Test
    void putNonExistingRendezVous() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        rendezVous.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        webTestClient
            .put()
            .uri(ENTITY_API_URL_ID, rendezVous.getId())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    void putWithIdMismatchRendezVous() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        rendezVous.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        webTestClient
            .put()
            .uri(ENTITY_API_URL_ID, longCount.incrementAndGet())
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    void putWithMissingIdPathParamRendezVous() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        rendezVous.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        webTestClient
            .put()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isEqualTo(405);

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    void partialUpdateRendezVousWithPatch() throws Exception {
        // Initialize the database
        insertedRendezVous = saveRendezVous(rendezVous);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the rendezVous using partial update
        RendezVous partialUpdatedRendezVous = new RendezVous();
        partialUpdatedRendezVous.setId(rendezVous.getId());

        partialUpdatedRendezVous.date(UPDATED_DATE).motif(UPDATED_MOTIF);

        webTestClient
            .patch()
            .uri(ENTITY_API_URL_ID, partialUpdatedRendezVous.getId())
            .contentType(MediaType.valueOf("application/merge-patch+json"))
            .bodyValue(om.writeValueAsBytes(partialUpdatedRendezVous))
            .exchange()
            .expectStatus()
            .isOk();

        // Validate the RendezVous in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertRendezVousUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedRendezVous, rendezVous),
            getPersistedRendezVous(rendezVous)
        );
    }

    @Test
    void partialUpdateRendezVousIntoOccupiedSlotIsRejected() throws Exception {
        insertedRendezVous = saveRendezVous(rendezVous);
        saveRendezVous(
            createEntity().date(UPDATED_DATE).heure(UPDATED_HEURE).animal(testAnimal).medecin(testMedecin).clinique(testClinique)
        );
        RendezVous patch = new RendezVous().id(insertedRendezVous.getId()).date(UPDATED_DATE).heure(UPDATED_HEURE);

        webTestClient
            .patch()
            .uri(ENTITY_API_URL_ID, patch.getId())
            .contentType(MediaType.valueOf("application/merge-patch+json"))
            .bodyValue(om.writeValueAsBytes(patch))
            .exchange()
            .expectStatus()
            .isBadRequest();
    }

    @Test
    void fullUpdateRendezVousWithPatch() throws Exception {
        // Initialize the database
        insertedRendezVous = saveRendezVous(rendezVous);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the rendezVous using partial update
        RendezVous partialUpdatedRendezVous = new RendezVous();
        partialUpdatedRendezVous.setId(rendezVous.getId());

        partialUpdatedRendezVous.date(UPDATED_DATE).heure(UPDATED_HEURE).motif(UPDATED_MOTIF);

        webTestClient
            .patch()
            .uri(ENTITY_API_URL_ID, partialUpdatedRendezVous.getId())
            .contentType(MediaType.valueOf("application/merge-patch+json"))
            .bodyValue(om.writeValueAsBytes(partialUpdatedRendezVous))
            .exchange()
            .expectStatus()
            .isOk();

        // Validate the RendezVous in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertRendezVousUpdatableFieldsEquals(partialUpdatedRendezVous, getPersistedRendezVous(partialUpdatedRendezVous));
    }

    @Test
    void patchNonExistingRendezVous() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        rendezVous.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        webTestClient
            .patch()
            .uri(ENTITY_API_URL_ID, rendezVous.getId())
            .contentType(MediaType.valueOf("application/merge-patch+json"))
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    void patchWithIdMismatchRendezVous() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        rendezVous.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        webTestClient
            .patch()
            .uri(ENTITY_API_URL_ID, longCount.incrementAndGet())
            .contentType(MediaType.valueOf("application/merge-patch+json"))
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isBadRequest();

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    void patchWithMissingIdPathParamRendezVous() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        rendezVous.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        webTestClient
            .patch()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.valueOf("application/merge-patch+json"))
            .bodyValue(om.writeValueAsBytes(rendezVous))
            .exchange()
            .expectStatus()
            .isEqualTo(405);

        // Validate the RendezVous in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    void deleteRendezVous() {
        // Initialize the database
        insertedRendezVous = saveRendezVous(rendezVous);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the rendezVous
        webTestClient
            .delete()
            .uri(ENTITY_API_URL_ID, rendezVous.getId())
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus()
            .isNoContent();

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    private void assertCreationRejectedAfter(RendezVous appointment) throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();

        webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(appointment))
            .exchange()
            .expectStatus()
            .isBadRequest();

        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    private RendezVous createThroughApi(RendezVous appointment) throws Exception {
        return webTestClient
            .post()
            .uri(ENTITY_API_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(om.writeValueAsBytes(appointment))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(RendezVous.class)
            .returnResult()
            .getResponseBody();
    }

    private RendezVous saveRendezVous(RendezVous appointment) {
        return trackCreatedRendezVous(rendezVousRepository.save(appointment).block());
    }

    private RendezVous trackCreatedRendezVous(RendezVous appointment) {
        if (appointment != null && appointment.getId() != null) {
            createdRendezVousIds.add(appointment.getId());
        }
        return appointment;
    }

    protected long getRepositoryCount() {
        return rendezVousRepository.count().block();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected RendezVous getPersistedRendezVous(RendezVous rendezVous) {
        return rendezVousRepository.findById(rendezVous.getId()).block();
    }

    protected void assertPersistedRendezVousToMatchAllProperties(RendezVous expectedRendezVous) {
        // Test fails because reactive api returns an empty object instead of null
        // assertRendezVousAllPropertiesEquals(expectedRendezVous, getPersistedRendezVous(expectedRendezVous));
        assertRendezVousUpdatableFieldsEquals(expectedRendezVous, getPersistedRendezVous(expectedRendezVous));
    }

    protected void assertPersistedRendezVousToMatchUpdatableProperties(RendezVous expectedRendezVous) {
        // Test fails because reactive api returns an empty object instead of null
        // assertRendezVousAllUpdatablePropertiesEquals(expectedRendezVous, getPersistedRendezVous(expectedRendezVous));
        assertRendezVousUpdatableFieldsEquals(expectedRendezVous, getPersistedRendezVous(expectedRendezVous));
    }
}
