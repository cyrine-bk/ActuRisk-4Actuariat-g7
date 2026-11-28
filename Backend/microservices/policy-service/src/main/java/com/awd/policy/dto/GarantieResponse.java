package com.awd.policy.dto;

import com.awd.policy.entity.TypeSoin;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Garantie renvoyee par l'API")
public record GarantieResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "HOSPITALISATION") TypeSoin typeSoin,
        @Schema(example = "80") Double tauxCouverture,
        @Schema(example = "5000.00") BigDecimal plafondAnnuel
) {
}
