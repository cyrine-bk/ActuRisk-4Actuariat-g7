package fr.acturisk.risque.service;

public class ProfilRisqueExistantException extends RuntimeException {
    public ProfilRisqueExistantException(String idAssure) {
        super("Un profil de risque existe déjà pour l’assuré " + idAssure + ".");
    }
}
