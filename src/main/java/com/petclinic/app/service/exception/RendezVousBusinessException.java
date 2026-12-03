package com.petclinic.app.service.exception;

import java.io.Serial;

/**
 * Signals a business rule violation while creating or updating a rendez-vous.
 */
public class RendezVousBusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String ENTITY_NAME = "rendezVous";

    private final String errorKey;

    public RendezVousBusinessException(String message, String errorKey) {
        super(message);
        this.errorKey = errorKey;
    }

    public String getEntityName() {
        return ENTITY_NAME;
    }

    public String getErrorKey() {
        return errorKey;
    }
}
