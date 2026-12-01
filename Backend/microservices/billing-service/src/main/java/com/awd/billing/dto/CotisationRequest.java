package com.awd.billing.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/** Creation manuelle (temporaire) : plus tard, creee par l'evenement contrat.active. */
public record CotisationRequest(
        @NotNull Long idContrat,
        @NotBlank String idAssure,
        @NotNull YearMonth periode,
        @NotNull @DecimalMin(value = "0.01") BigDecimal montant,
        @NotNull LocalDate dateEcheance) {}
