package com.awd.claim.exception;

/** Regle metier non respectee (ex : contrat introuvable ou non actif) -> HTTP 422. */
public class InvalidClaimException extends RuntimeException {

    public InvalidClaimException(String message) {
        super(message);
    }
}
