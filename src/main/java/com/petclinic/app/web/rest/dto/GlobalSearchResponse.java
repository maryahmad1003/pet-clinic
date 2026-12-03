package com.petclinic.app.web.rest.dto;

import java.util.List;

/** Grouped results returned by the global search endpoint. */
public record GlobalSearchResponse(
    List<GlobalSearchResult> clients,
    List<GlobalSearchResult> animaux,
    List<GlobalSearchResult> medecins,
    List<GlobalSearchResult> cliniques
) {
    public static GlobalSearchResponse empty() {
        return new GlobalSearchResponse(List.of(), List.of(), List.of(), List.of());
    }
}
