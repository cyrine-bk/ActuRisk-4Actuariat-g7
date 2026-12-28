package com.awd.billing.event;

import java.math.BigDecimal;

/** Evenement sinistre.approuve de claim-service (champs utiles au remboursement). */
public record SinistreApprouveEvent(Long idSinistre, String numeroSinistre, String idAssure, BigDecimal montant) {
}
