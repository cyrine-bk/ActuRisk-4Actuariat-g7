package com.awd.billing.dto;

import com.awd.billing.entity.Cotisation;
import com.awd.billing.entity.StatutCotisation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public record CotisationResponse(Long id, Long idContrat, String idAssure, YearMonth periode,
                                 BigDecimal montant, LocalDate dateEcheance, StatutCotisation statut) {
    public static CotisationResponse from(Cotisation c) {
        return new CotisationResponse(c.getId(), c.getIdContrat(), c.getIdAssure(), c.getPeriode(),
                c.getMontant(), c.getDateEcheance(), c.getStatut());
    }
}
