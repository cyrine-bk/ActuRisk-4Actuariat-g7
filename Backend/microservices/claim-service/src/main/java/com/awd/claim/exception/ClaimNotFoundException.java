package com.awd.claim.exception;

public class ClaimNotFoundException extends RuntimeException {

    public ClaimNotFoundException(Long id) {
        super("Sinistre introuvable avec l'id " + id);
    }
}
