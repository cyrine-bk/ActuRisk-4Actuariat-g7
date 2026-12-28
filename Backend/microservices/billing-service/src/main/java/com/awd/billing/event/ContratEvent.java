package com.awd.billing.event;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Evenements contrat.active et contrat.resilie de policy-service (champs utiles a la facturation). */
public record ContratEvent(Long idContrat, String numeroContrat, String idAssure, String statut,
                           BigDecimal primeMensuelle, LocalDate dateDebut, LocalDate dateFin) {
}
