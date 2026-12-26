package com.awd.claim.dto;

import com.awd.claim.model.TypeSoin;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Donnees de declaration d'un sinistre")
public record ClaimRequest(

        @NotNull(message = "policyId est obligatoire")
        @Positive(message = "policyId doit etre positif")
        @Schema(example = "1")
        Long policyId,

        @NotNull(message = "incidentDate est obligatoire")
        @PastOrPresent(message = "incidentDate ne peut pas etre dans le futur")
        @Schema(example = "2026-11-20")
        LocalDate incidentDate,

        @NotBlank(message = "description est obligatoire")
        @Size(max = 1000, message = "description : 1000 caracteres maximum")
        @Schema(example = "Consultation et soins dentaires suite a un accident")
        String description,

        @NotNull(message = "claimedAmount est obligatoire")
        @DecimalMin(value = "0.01", message = "claimedAmount doit etre superieur a 0")
        @Schema(example = "450.00")
        BigDecimal claimedAmount,

        @NotNull(message = "typeSoin est obligatoire")
        @Schema(example = "DENTAIRE")
        TypeSoin typeSoin
) {
}
