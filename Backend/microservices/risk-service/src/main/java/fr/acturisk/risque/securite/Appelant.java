package fr.acturisk.risque.securite;

import org.springframework.security.core.Authentication;

/** Identite de l'appelant, lue dans le jeton. */
public final class Appelant {

    private Appelant() {
    }

    /**
     * @return null pour un actuaire ou un service (predictive-scoring) (acces a tous les dossiers) ; sinon l'identifiant Keycloak (sub)
     * de l'appelant, seul idAssure dont il peut voir les dossiers.
     */
    public static String idAssureImpose(Authentication auth) {
        boolean voitTout = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ACTUAIRE") || a.getAuthority().equals("ROLE_SERVICE"));
        return voitTout ? null : auth.getName();
    }
}
