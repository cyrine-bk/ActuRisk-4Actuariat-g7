package com.awd.policy.dto;

import com.awd.policy.entity.TypeSoin;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Schema(description = "Garantie envoyee avec une formule")
public record GarantieRequest(

        @Schema(description = "Type de soin couvert", example = "HOSPITALISATION")
        @NotNull(message = "typeSoin is required")
        TypeSoin typeSoin,

        @Schema(description = "Taux de couverture en pourcentage", example = "80")
        @NotNull(message = "tauxCouverture is required")
        @DecimalMin(value = "0", message = "tauxCouverture must be between 0 and 100")
        @DecimalMax(value = "100", message = "tauxCouverture must be between 0 and 100")
        Double tauxCouverture,

        @Schema(description = "Plafond annuel rembourse", example = "5000.00")
        @NotNull(message = "plafondAnnuel is required")
        @Positive(message = "plafondAnnuel must be positive")
        BigDecimal plafondAnnuel
) {
}
