package com.petclinic.app.web.rest;

import com.petclinic.app.service.GlobalSearchService;
import com.petclinic.app.web.rest.dto.GlobalSearchResponse;
import com.petclinic.app.web.rest.dto.GlobalSearchResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** REST endpoint for searching across the main Pet Clinic entities. */
@RestController
@RequestMapping("/api/search")
public class GlobalSearchResource {

    private final GlobalSearchService globalSearchService;

    public GlobalSearchResource(GlobalSearchService globalSearchService) {
        this.globalSearchService = globalSearchService;
    }

    @GetMapping
    public Mono<ResponseEntity<GlobalSearchResponse>> search(@RequestParam(name = "query", required = false) String query) {
        return globalSearchService.search(query).map(this::toRestResponse).map(ResponseEntity::ok);
    }

    private GlobalSearchResponse toRestResponse(com.petclinic.app.service.dto.GlobalSearchResponse response) {
        return new GlobalSearchResponse(
            response.clients().stream().map(this::toRestResult).toList(),
            response.animaux().stream().map(this::toRestResult).toList(),
            response.medecins().stream().map(this::toRestResult).toList(),
            response.cliniques().stream().map(this::toRestResult).toList()
        );
    }

    private GlobalSearchResult toRestResult(com.petclinic.app.service.dto.GlobalSearchResult result) {
        return new GlobalSearchResult(
            result.id(),
            GlobalSearchResult.Type.valueOf(result.type().name()),
            result.label(),
            result.subtitle()
        );
    }
}
