package com.awd.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

@Schema(description = "Donnees pour creer ou modifier un contrat")
public record ContratRequest(

        @Schema(description = "Identifiant de l'assure dans Keycloak. Obligatoire pour un gestionnaire, ignore pour un assure", example = "a1b2c3d4-assure-01")
        @Size(max = 100, message = "idAssure must not exceed 100 characters")
        String idAssure,

        @Schema(description = "Id de la formule choisie", example = "1")
        @NotNull(message = "formuleId is required")
        Long formuleId,

        @Schema(description = "Date de debut", example = "2026-12-01", type = "string", format = "date")
        @NotNull(message = "dateDebut is required")
        LocalDate dateDebut,

        @Schema(description = "Date de fin (optionnelle)", example = "2027-11-30", type = "string", format = "date")
        LocalDate dateFin
) {

    public ContratRequest avecIdAssure(String id) {
        return new ContratRequest(id, formuleId, dateDebut, dateFin);
    }
}
