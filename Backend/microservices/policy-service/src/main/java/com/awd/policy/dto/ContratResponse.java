package com.awd.policy.dto;

import com.awd.policy.entity.StatutContrat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Contrat renvoye par l'API")
public record ContratResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "CTR-2026-3F9A12BC") String numeroContrat,
        @Schema(example = "a1b2c3d4-assure-01") String idAssure,
        @Schema(example = "2026-12-01", type = "string", format = "date") LocalDate dateDebut,
        @Schema(example = "2027-11-30", type = "string", format = "date") LocalDate dateFin,
        @Schema(example = "45.00") BigDecimal primeMensuelle,
        @Schema(example = "0.35") Double scoreRisque,
        @Schema(example = "BROUILLON") StatutContrat statut,
        @Schema(example = "1") Long formuleId,
        @Schema(example = "Confort") String formuleNom
) {
}
