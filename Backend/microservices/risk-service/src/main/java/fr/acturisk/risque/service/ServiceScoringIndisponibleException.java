package fr.acturisk.risque.service;

public class ServiceScoringIndisponibleException extends RuntimeException {
    public ServiceScoringIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }

    public ServiceScoringIndisponibleException(String message) {
        super(message);
    }
}
