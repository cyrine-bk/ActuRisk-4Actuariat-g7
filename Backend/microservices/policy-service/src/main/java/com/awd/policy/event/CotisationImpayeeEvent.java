package com.awd.policy.event;

/** Evenement cotisation.impayee attendu de billing-service. */
public record CotisationImpayeeEvent(Long idCotisation, Long idContrat) {
}
