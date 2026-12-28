package com.awd.policy.dto;

import java.math.BigDecimal;

/** Demande de prime ajustee envoyee a predictive-scoring. */
public record DevisRequest(String idAssure, Long idFormule, BigDecimal primeDeBase) {
}
