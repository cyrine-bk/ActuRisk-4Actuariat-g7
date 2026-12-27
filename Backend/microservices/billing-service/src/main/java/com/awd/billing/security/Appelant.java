package com.awd.billing.security;

import org.springframework.security.core.Authentication;

/** Identite de l'appelant, lue dans le jeton. */
public final class Appelant {

    private Appelant() {
    }

    /**
     * @return null pour un gestionnaire (acces a tous les dossiers) ; sinon l'identifiant Keycloak (sub)
     * de l'appelant, seul idAssure dont il peut voir les dossiers.
     */
    public static String idAssureImpose(Authentication auth) {
        boolean gestionnaire = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_GESTIONNAIRE"));
        return gestionnaire ? null : auth.getName();
    }
}
