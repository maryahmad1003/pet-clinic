package com.petclinic.app.web.rest.dto;

/** A single result returned by the global search. */
public record GlobalSearchResult(Long id, Type type, String label, String subtitle) {
    public enum Type {
        CLIENT,
        ANIMAL,
        MEDECIN,
        CLINIQUE,
    }
}
