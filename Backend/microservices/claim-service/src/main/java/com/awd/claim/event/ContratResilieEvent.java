package com.awd.claim.event;

/** Partie de l'evenement contrat.resilie utile a claim-service (les autres champs sont ignores). */
public record ContratResilieEvent(Long idContrat, String numeroContrat) {
}
