package com.awd.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Formule renvoyee par l'API")
public record FormuleResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Confort") String nom,
        @Schema(example = "45.00") BigDecimal primeDeBase,
        @Schema(example = "Formule intermediaire avec optique et dentaire") String description,
        List<GarantieResponse> garanties
) {
}
