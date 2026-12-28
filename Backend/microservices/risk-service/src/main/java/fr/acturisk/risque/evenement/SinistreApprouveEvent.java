package fr.acturisk.risque.evenement;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Charge utile publiée par claim-service sur la clé sinistre.approuve. */
public record SinistreApprouveEvent(
        Long idSinistre,
        String numeroSinistre,
        Long idContrat,
        String idAssure,
        String typeSoin,
        BigDecimal montant,
        LocalDate dateIncident) {
}
