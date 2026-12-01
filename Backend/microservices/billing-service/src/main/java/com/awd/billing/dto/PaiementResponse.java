package com.awd.billing.dto;

import com.awd.billing.entity.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaiementResponse(Long id, Long idCotisation, Long idSinistre, String idAssure,
                               BigDecimal montant, SensPaiement sens, MoyenPaiement moyen,
                               LocalDateTime datePaiement, StatutPaiement statut) {
    public static PaiementResponse from(Paiement p) {
        return new PaiementResponse(p.getId(), p.getIdCotisation(), p.getIdSinistre(), p.getIdAssure(),
                p.getMontant(), p.getSens(), p.getMoyen(), p.getDatePaiement(), p.getStatut());
    }
}
