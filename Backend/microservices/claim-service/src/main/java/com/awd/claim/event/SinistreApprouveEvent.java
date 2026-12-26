package com.awd.claim.event;

import com.awd.claim.model.Claim;
import com.awd.claim.model.TypeSoin;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Contenu de l'evenement sinistre.approuve (remboursement a faire par billing-service). */
public record SinistreApprouveEvent(Long idSinistre, String numeroSinistre, Long idContrat, String idAssure,
                                    TypeSoin typeSoin, BigDecimal montant, LocalDate dateIncident) {

    public static SinistreApprouveEvent of(Claim c) {
        return new SinistreApprouveEvent(c.getId(), c.getClaimNumber(), c.getPolicyId(), c.getIdAssure(),
                c.getTypeSoin(), c.getApprovedAmount(), c.getIncidentDate());
    }
}
