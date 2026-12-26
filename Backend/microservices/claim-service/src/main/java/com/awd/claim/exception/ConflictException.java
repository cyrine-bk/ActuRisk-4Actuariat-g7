package com.awd.claim.exception;

/** Demande valide mais refusee par une regle metier (409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
