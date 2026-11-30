package fr.acturisk.risque.service;

public class ParametreRisqueExistantException extends RuntimeException {
    public ParametreRisqueExistantException(String facteur) {
        super("Un paramètre de risque existe déjà pour le facteur " + facteur + ".");
    }
}
