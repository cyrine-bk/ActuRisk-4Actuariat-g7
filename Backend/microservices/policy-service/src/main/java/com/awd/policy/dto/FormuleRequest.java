package com.awd.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Donnees pour creer ou modifier une formule")
public record FormuleRequest(

        @Schema(description = "Nom de la formule (unique)", example = "Confort")
        @NotBlank(message = "nom is required")
        @Size(max = 100, message = "nom must not exceed 100 characters")
        String nom,

        @Schema(description = "Prime mensuelle de base", example = "45.00")
        @NotNull(message = "primeDeBase is required")
        @Positive(message = "primeDeBase must be positive")
        BigDecimal primeDeBase,

        @Schema(description = "Description de la formule", example = "Formule intermediaire avec optique et dentaire")
        @Size(max = 500, message = "description must not exceed 500 characters")
        String description,

        @Schema(description = "Garanties de la formule (au moins une)")
        @NotEmpty(message = "a formule must have at least one garantie")
        List<@Valid GarantieRequest> garanties
) {
}
