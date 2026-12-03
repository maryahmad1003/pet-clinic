package com.petclinic.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.petclinic.app.domain.Animal;
import com.petclinic.app.domain.Clinique;
import com.petclinic.app.domain.Medecin;
import com.petclinic.app.domain.RendezVous;
import com.petclinic.app.repository.MedecinRepository;
import com.petclinic.app.repository.RendezVousRepository;
import com.petclinic.app.service.exception.RendezVousBusinessException;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class RendezVousServiceTest {

    @Mock
    private RendezVousRepository rendezVousRepository;

    @Mock
    private MedecinRepository medecinRepository;

    private RendezVousService rendezVousService;

    @BeforeEach
    void setUp() {
        rendezVousService = new RendezVousService(rendezVousRepository, medecinRepository);
    }

    @Test
    void saveAcceptsAvailableFutureSlotForDoctorsClinic() {
        RendezVous rendezVous = appointment(LocalDate.now().plusDays(1), 10, 4);
        when(medecinRepository.findById(2L)).thenReturn(Mono.just(doctorAtClinic(3L)));
        when(rendezVousRepository.countByMedecinAndCreneau(2L, rendezVous.getDate(), rendezVous.getHeure())).thenReturn(Mono.just(0L));
        when(rendezVousRepository.save(rendezVous)).thenReturn(Mono.just(rendezVous));

        StepVerifier.create(rendezVousService.save(rendezVous)).expectNext(rendezVous).verifyComplete();

        verify(rendezVousRepository).save(rendezVous);
    }

    @Test
    void saveRejectsAppointmentInThePast() {
        RendezVous rendezVous = appointment(LocalDate.now().minusDays(1), 10, 4);

        StepVerifier.create(rendezVousService.save(rendezVous))
            .expectErrorSatisfies(error -> assertThat(((RendezVousBusinessException) error).getErrorKey()).isEqualTo("datepassee"))
            .verify();
    }

    @Test
    void saveRejectsAppointmentWithoutDate() {
        RendezVous rendezVous = appointment(null, 10, 4);

        StepVerifier.create(rendezVousService.save(rendezVous))
            .expectErrorSatisfies(error -> assertThat(((RendezVousBusinessException) error).getErrorKey()).isEqualTo("dateobligatoire"))
            .verify();
    }

    @Test
    void saveRejectsAppointmentWithoutRequiredRelations() {
        RendezVous rendezVous = new RendezVous().date(LocalDate.now().plusDays(1)).heure("10:04").motif("Consultation");

        StepVerifier.create(rendezVousService.save(rendezVous))
            .expectErrorSatisfies(error ->
                assertThat(((RendezVousBusinessException) error).getErrorKey()).isEqualTo("relationsobligatoires")
            )
            .verify();
    }

    @Test
    void saveRejectsAppointmentWithUnknownDoctor() {
        RendezVous rendezVous = appointment(LocalDate.now().plusDays(1), 10, 4);
        when(medecinRepository.findById(2L)).thenReturn(Mono.empty());

        StepVerifier.create(rendezVousService.save(rendezVous))
            .expectErrorSatisfies(error -> assertThat(((RendezVousBusinessException) error).getErrorKey()).isEqualTo("medecinintrouvable"))
            .verify();
    }

    @Test
    void saveRejectsClinicThatDoesNotBelongToDoctor() {
        RendezVous rendezVous = appointment(LocalDate.now().plusDays(1), 10, 4);
        when(medecinRepository.findById(2L)).thenReturn(Mono.just(doctorAtClinic(99L)));

        StepVerifier.create(rendezVousService.save(rendezVous))
            .expectErrorSatisfies(error -> assertThat(((RendezVousBusinessException) error).getErrorKey()).isEqualTo("cliniquemedecin"))
            .verify();
    }

    @Test
    void saveRejectsDoctorAlreadyBookedForSlot() {
        RendezVous rendezVous = appointment(LocalDate.now().plusDays(1), 10, 4);
        when(medecinRepository.findById(2L)).thenReturn(Mono.just(doctorAtClinic(3L)));
        when(rendezVousRepository.countByMedecinAndCreneau(2L, rendezVous.getDate(), rendezVous.getHeure())).thenReturn(Mono.just(1L));

        StepVerifier.create(rendezVousService.save(rendezVous))
            .expectErrorSatisfies(error -> assertThat(((RendezVousBusinessException) error).getErrorKey()).isEqualTo("creneauindisponible"))
            .verify();
    }

    private static RendezVous appointment(LocalDate date, int hour, int minute) {
        return new RendezVous()
            .date(date)
            .heure("%02d:%02d".formatted(hour, minute))
            .motif("Consultation")
            .animal(new Animal().id(1L))
            .medecin(new Medecin().id(2L))
            .clinique(new Clinique().id(3L));
    }

    private static Medecin doctorAtClinic(Long cliniqueId) {
        Medecin medecin = new Medecin().id(2L);
        medecin.setCliniqueId(cliniqueId);
        return medecin;
    }
}
