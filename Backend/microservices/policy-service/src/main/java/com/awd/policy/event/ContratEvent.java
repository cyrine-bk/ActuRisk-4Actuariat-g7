package com.awd.policy.event;

import com.awd.policy.entity.Contrat;
import com.awd.policy.entity.StatutContrat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Contenu des evenements contrat.active et contrat.resilie.
 * ancienStatut distingue une premiere activation (BROUILLON) d'une reprise (SUSPENDU).
 */
public record ContratEvent(Long idContrat, String numeroContrat, String idAssure,
                           StatutContrat ancienStatut, StatutContrat statut,
                           BigDecimal primeMensuelle, LocalDate dateDebut, LocalDate dateFin) {

    public static ContratEvent of(Contrat c, StatutContrat ancienStatut) {
        return new ContratEvent(c.getId(), c.getNumeroContrat(), c.getIdAssure(), ancienStatut,
                c.getStatut(), c.getPrimeMensuelle(), c.getDateDebut(), c.getDateFin());
    }
}
