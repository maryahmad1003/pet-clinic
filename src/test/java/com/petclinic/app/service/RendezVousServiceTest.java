package com.petclinic.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.petclinic.app.domain.Animal;
import com.petclinic.app.domain.Clinique;
import com.petclinic.app.domain.Medecin;
import com.petclinic.app.domain.RendezVous;
import com.petclinic.app.repository.AnimalRepository;
import com.petclinic.app.repository.CliniqueRepository;
import com.petclinic.app.repository.MedecinRepository;
import com.petclinic.app.repository.RendezVousRepository;
import com.petclinic.app.service.exception.RendezVousBusinessException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class RendezVousServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    @Mock
    private AnimalRepository animalRepository;

    @Mock
    private CliniqueRepository cliniqueRepository;

    @Mock
    private RendezVousRepository rendezVousRepository;

    @Mock
    private MedecinRepository medecinRepository;

    private RendezVousService rendezVousService;

    @BeforeEach
    void setUp() {
        rendezVousService = new RendezVousService(animalRepository, cliniqueRepository, rendezVousRepository, medecinRepository, CLOCK);
    }

    @Test
    void saveAcceptsAvailableFutureSlotForDoctorsClinic() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L);
        stubValidReferences(rendezVous, 3L);
        when(rendezVousRepository.countByMedecinAndCreneau(2L, rendezVous.getDate(), rendezVous.getHeure())).thenReturn(Mono.just(0L));
        when(rendezVousRepository.save(rendezVous)).thenReturn(Mono.just(rendezVous));

        StepVerifier.create(rendezVousService.save(rendezVous)).expectNext(rendezVous).verifyComplete();

        verify(rendezVousRepository).save(rendezVous);
    }

    @Test
    void saveRejectsAppointmentOnEarlierDate() {
        RendezVous rendezVous = appointment(TODAY.minusDays(1), "10:00", 2L);

        expectErrorKey(rendezVousService.save(rendezVous), "datepassee");
    }

    @Test
    void saveRejectsAppointmentWithoutDate() {
        RendezVous rendezVous = appointment(null, "10:00", 2L);

        expectErrorKey(rendezVousService.save(rendezVous), "dateobligatoire");
    }

    @Test
    void saveRejectsAppointmentTodayAtAnEarlierTime() {
        RendezVous rendezVous = appointment(TODAY, "11:59", 2L);

        expectErrorKey(rendezVousService.save(rendezVous), "heurepassee");
    }

    @Test
    void saveAcceptsAppointmentTodayAtALaterTime() {
        RendezVous rendezVous = appointment(TODAY, "12:01", 2L);
        stubValidReferences(rendezVous, 3L);
        when(rendezVousRepository.countByMedecinAndCreneau(2L, rendezVous.getDate(), rendezVous.getHeure())).thenReturn(Mono.just(0L));
        when(rendezVousRepository.save(rendezVous)).thenReturn(Mono.just(rendezVous));

        StepVerifier.create(rendezVousService.save(rendezVous)).expectNext(rendezVous).verifyComplete();
    }

    @Test
    void saveRejectsMissingHour() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), null, 2L);

        expectErrorKey(rendezVousService.save(rendezVous), "heureobligatoire");
    }

    @Test
    void saveRejectsInvalidHour() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "24:00", 2L);

        expectErrorKey(rendezVousService.save(rendezVous), "heureinvalide");
    }

    @Test
    void saveRejectsMissingRequiredRelations() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L);
        rendezVous.setAnimal(null);

        expectErrorKey(rendezVousService.save(rendezVous), "relationsobligatoires");
    }

    @Test
    void saveRejectsUnknownAnimal() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L);
        when(animalRepository.findById(1L)).thenReturn(Mono.empty());

        expectErrorKey(rendezVousService.save(rendezVous), "animalintrouvable");
    }

    @Test
    void saveRejectsUnknownClinic() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L);
        when(animalRepository.findById(1L)).thenReturn(Mono.just(new Animal().id(1L)));
        when(cliniqueRepository.findById(3L)).thenReturn(Mono.empty());

        expectErrorKey(rendezVousService.save(rendezVous), "cliniqueintrouvable");
    }

    @Test
    void saveRejectsUnknownDoctor() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L);
        when(animalRepository.findById(1L)).thenReturn(Mono.just(new Animal().id(1L)));
        when(cliniqueRepository.findById(3L)).thenReturn(Mono.just(new Clinique().id(3L)));
        when(medecinRepository.findById(2L)).thenReturn(Mono.empty());

        expectErrorKey(rendezVousService.save(rendezVous), "medecinintrouvable");
    }

    @Test
    void saveRejectsClinicThatDoesNotBelongToDoctor() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L);
        stubValidReferences(rendezVous, 99L);

        expectErrorKey(rendezVousService.save(rendezVous), "cliniquemedecin");
    }

    @Test
    void saveRejectsDoctorAlreadyBookedForSlot() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L);
        stubValidReferences(rendezVous, 3L);
        when(rendezVousRepository.countByMedecinAndCreneau(2L, rendezVous.getDate(), rendezVous.getHeure())).thenReturn(Mono.just(1L));

        expectErrorKey(rendezVousService.save(rendezVous), "creneauindisponible");
    }

    @Test
    void differentDoctorsCanUseTheSameSlot() {
        RendezVous first = appointment(TODAY.plusDays(1), "10:00", 2L);
        RendezVous second = appointment(TODAY.plusDays(1), "10:00", 4L);
        stubValidReferences(first, 3L);
        stubValidReferences(second, 3L);
        when(rendezVousRepository.countByMedecinAndCreneau(2L, first.getDate(), first.getHeure())).thenReturn(Mono.just(0L));
        when(rendezVousRepository.countByMedecinAndCreneau(4L, second.getDate(), second.getHeure())).thenReturn(Mono.just(0L));
        when(rendezVousRepository.save(first)).thenReturn(Mono.just(first));
        when(rendezVousRepository.save(second)).thenReturn(Mono.just(second));

        StepVerifier.create(rendezVousService.save(first)).expectNext(first).verifyComplete();
        StepVerifier.create(rendezVousService.save(second)).expectNext(second).verifyComplete();
    }

    @Test
    void updateAcceptsAnAvailableSlotAndExcludesTheCurrentAppointment() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L).id(7L);
        stubValidReferences(rendezVous, 3L);
        when(
            rendezVousRepository.countByMedecinAndCreneauExcludingRendezVous(2L, rendezVous.getDate(), rendezVous.getHeure(), 7L)
        ).thenReturn(Mono.just(0L));
        when(rendezVousRepository.save(rendezVous)).thenReturn(Mono.just(rendezVous));

        StepVerifier.create(rendezVousService.update(rendezVous)).expectNext(rendezVous).verifyComplete();
    }

    @Test
    void updateRejectsAnOccupiedSlot() {
        RendezVous rendezVous = appointment(TODAY.plusDays(1), "10:00", 2L).id(7L);
        stubValidReferences(rendezVous, 3L);
        when(
            rendezVousRepository.countByMedecinAndCreneauExcludingRendezVous(2L, rendezVous.getDate(), rendezVous.getHeure(), 7L)
        ).thenReturn(Mono.just(1L));

        expectErrorKey(rendezVousService.update(rendezVous), "creneauindisponible");
    }

    @Test
    void partialUpdateMergesExistingFieldsBeforeValidating() {
        RendezVous existing = appointment(TODAY.plusDays(1), "10:00", 2L).id(7L);
        RendezVous patch = new RendezVous().id(7L).motif("Vaccination");
        stubValidReferences(existing, 3L);
        when(rendezVousRepository.findById(7L)).thenReturn(Mono.just(existing));
        when(rendezVousRepository.countByMedecinAndCreneauExcludingRendezVous(2L, existing.getDate(), existing.getHeure(), 7L)).thenReturn(
            Mono.just(0L)
        );
        when(rendezVousRepository.save(existing)).thenReturn(Mono.just(existing));

        StepVerifier.create(rendezVousService.partialUpdate(patch))
            .assertNext(updated -> assertThat(updated.getMotif()).isEqualTo("Vaccination"))
            .verifyComplete();
    }

    @Test
    void partialUpdateRejectsMergedStateWithOccupiedSlot() {
        RendezVous existing = appointment(TODAY.plusDays(1), "10:00", 2L).id(7L);
        RendezVous patch = new RendezVous().id(7L).date(TODAY.plusDays(2)).heure("11:00");
        stubValidReferences(existing, 3L);
        when(rendezVousRepository.findById(7L)).thenReturn(Mono.just(existing));
        when(rendezVousRepository.countByMedecinAndCreneauExcludingRendezVous(2L, TODAY.plusDays(2), "11:00", 7L)).thenReturn(
            Mono.just(1L)
        );

        expectErrorKey(rendezVousService.partialUpdate(patch), "creneauindisponible");
    }

    private void stubValidReferences(RendezVous rendezVous, Long doctorsClinicId) {
        when(animalRepository.findById(rendezVous.getAnimalId())).thenReturn(Mono.just(new Animal().id(rendezVous.getAnimalId())));
        when(cliniqueRepository.findById(rendezVous.getCliniqueId())).thenReturn(Mono.just(new Clinique().id(rendezVous.getCliniqueId())));
        when(medecinRepository.findById(rendezVous.getMedecinId())).thenReturn(
            Mono.just(doctorAtClinic(rendezVous.getMedecinId(), doctorsClinicId))
        );
    }

    private static RendezVous appointment(LocalDate date, String heure, Long medecinId) {
        return new RendezVous()
            .date(date)
            .heure(heure)
            .motif("Consultation")
            .animal(new Animal().id(1L))
            .medecin(new Medecin().id(medecinId))
            .clinique(new Clinique().id(3L));
    }

    private static Medecin doctorAtClinic(Long doctorId, Long cliniqueId) {
        Medecin medecin = new Medecin().id(doctorId);
        medecin.setCliniqueId(cliniqueId);
        return medecin;
    }

    private static void expectErrorKey(Mono<RendezVous> result, String expectedKey) {
        StepVerifier.create(result)
            .expectErrorSatisfies(error -> assertThat(((RendezVousBusinessException) error).getErrorKey()).isEqualTo(expectedKey))
            .verify();
    }
}
