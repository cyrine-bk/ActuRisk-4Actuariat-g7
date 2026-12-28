package fr.acturisk.risque.securite;

import org.springframework.security.core.Authentication;

/** Identité et rôle de l’appelant extraits du jeton Keycloak. */
public final class Appelant {

    private Appelant() {
    }

    public static boolean aRole(Authentication auth, String role) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    public static boolean estGestionnaire(Authentication auth) {
        return aRole(auth, "GESTIONNAIRE");
    }

    public static boolean estActuaire(Authentication auth) {
        return aRole(auth, "ACTUAIRE");
    }

    /** Appel d’un autre microservice (predictive-scoring), sans utilisateur connecté. */
    public static boolean estService(Authentication auth) {
        return aRole(auth, "SERVICE");
    }

    /** Retourne l’identifiant Keycloak (sub) pour un assuré, ou null pour un gestionnaire, un actuaire ou un service. */
    public static String idAssureImpose(Authentication auth) {
        return (estGestionnaire(auth) || estActuaire(auth) || estService(auth)) ? null : auth.getName();
    }
}
