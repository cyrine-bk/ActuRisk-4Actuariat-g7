package com.awd.policy.dto;

import java.math.BigDecimal;

/** Partie du devis utile au contrat. scoreUtilise : de 0 (risque faible) a 1. */
public record DevisResponse(BigDecimal primeAjustee, Double scoreUtilise) {
}
