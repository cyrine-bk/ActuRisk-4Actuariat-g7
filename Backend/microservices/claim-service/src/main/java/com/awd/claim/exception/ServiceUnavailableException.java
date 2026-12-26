package com.awd.claim.exception;

/** Un service appele de maniere synchrone (policy-service) est indisponible -> HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
