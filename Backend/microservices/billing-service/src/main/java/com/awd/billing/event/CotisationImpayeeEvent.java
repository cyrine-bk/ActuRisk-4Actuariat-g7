package com.awd.billing.event;

/** Evenement cotisation.impayee : policy-service suspend le contrat. */
public record CotisationImpayeeEvent(Long idCotisation, Long idContrat) {
}
