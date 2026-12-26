package com.awd.claim.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Vue minimale d'un contrat renvoye par policy-service (GET /api/contrats/{id}). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ContratDto(
        Long id,
        String numeroContrat,
        String idAssure,
        LocalDate dateDebut,
        LocalDate dateFin,
        BigDecimal primeMensuelle,
        String statut,
        Long formuleId,
        String formuleNom
) {
}
