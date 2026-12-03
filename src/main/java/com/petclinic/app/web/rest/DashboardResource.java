package com.petclinic.app.web.rest;

import com.petclinic.app.service.AnimalService;
import com.petclinic.app.service.RendezVousService;
import com.petclinic.app.web.rest.dto.DashboardAnimalCountResponse;
import com.petclinic.app.web.rest.dto.DashboardAppointmentCountResponse;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** REST endpoints for dashboard summaries. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardResource {

    private final AnimalService animalService;
    private final RendezVousService rendezVousService;

    public DashboardResource(AnimalService animalService, RendezVousService rendezVousService) {
        this.animalService = animalService;
        this.rendezVousService = rendezVousService;
    }

    @GetMapping("/animals/count")
    public Mono<ResponseEntity<DashboardAnimalCountResponse>> getAnimalCount() {
        return animalService.countAll().map(total -> ResponseEntity.ok(new DashboardAnimalCountResponse(total)));
    }

    @GetMapping("/appointments/today")
    public Mono<ResponseEntity<DashboardAppointmentCountResponse>> getTodayAppointmentCount() {
        return rendezVousService
            .countAllByDate(LocalDate.now())
            .map(total -> ResponseEntity.ok(new DashboardAppointmentCountResponse(total)));
    }
}
