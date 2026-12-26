package com.awd.claim.dto;

import com.awd.claim.model.TypeSoin;

import java.math.BigDecimal;

/** tauxCouverture est un pourcentage (80 = 80 %). */
public record GarantieDto(TypeSoin typeSoin, BigDecimal tauxCouverture, BigDecimal plafondAnnuel) {
}
