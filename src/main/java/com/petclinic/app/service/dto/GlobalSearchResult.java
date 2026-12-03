package com.petclinic.app.service.dto;

/** A single result produced by the global search service. */
public record GlobalSearchResult(Long id, Type type, String label, String subtitle) {
    public enum Type {
        CLIENT,
        ANIMAL,
        MEDECIN,
        CLINIQUE,
    }
}
