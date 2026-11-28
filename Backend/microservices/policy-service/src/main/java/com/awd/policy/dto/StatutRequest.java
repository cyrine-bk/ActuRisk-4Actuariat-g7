package com.awd.policy.dto;

import com.awd.policy.entity.StatutContrat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Nouveau statut du contrat")
public record StatutRequest(

        @Schema(description = "Nouveau statut", example = "ACTIF")
        @NotNull(message = "statut is required")
        StatutContrat statut
) {
}
