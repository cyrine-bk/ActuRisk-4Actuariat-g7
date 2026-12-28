package fr.acturisk.risque.evenement;

import java.time.LocalDateTime;

/** Sans donnée de santé : predictive-scoring relit le profil par un appel sécurisé. */
public record ProfilRisqueModifieEvent(String idAssure, LocalDateTime dateMiseAJour) {
}
