package com.awd.claim.dto;

/** Vue du contrat utile a claim-service (memes cles que le JSON de policy-service). */
public record ContratDto(Long id, String numeroContrat, String idAssure, String statut, Long formuleId) {

    public boolean estActif() {
        return "ACTIF".equals(statut);
    }
}
