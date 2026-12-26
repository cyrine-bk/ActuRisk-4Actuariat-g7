# gateway

API Gateway (Spring Cloud Gateway) : point d'entree unique d'ActuRisk.

- Port : 8090 (8080 est deja utilise par Oracle sur le poste)
- Routes dynamiques via Eureka (`lb://nom-du-service`)
- Portail Swagger unifie : http://localhost:8090/swagger-ui.html
- Circuit Breaker sur chaque route, reponse de repli : `/fallback/{service}`

| Chemin | Microservice |
| --- | --- |
| /api/cotisations/**, /api/paiements/** | billing-service |
| /api/formules/**, /api/contrats/** | policy-service |
| /api/claims/** | claim-service |
| /api/risk-profiles/**, /api/risk-parameters/** | risk-service |
| /api/scoring/** | predictive-scoring |

## Load balancing
- Algorithme par defaut : observer les logs DEBUG (classe utilisee pour choisir l'instance) avec deux instances d'un meme service.
- Algorithme Random applique uniquement a policy-service : `LoadBalancerConfig` + `PolicyLoadBalancerConfig`.

## Circuit Breaker
Arreter un microservice, renvoyer plusieurs requetes vers sa route : la gateway repond
`{"message": "Service ... temporairement indisponible", "degraded": true}`.

## Lancement

Lancer d'abord Eureka, puis :

mvn spring-boot:run

## Securite Keycloak (centralisee a la gateway)
Cours "Securiser les microservices avec Keycloak", approche A : la gateway est le resource server de
tout le projet. Elle verifie le jeton JWT du realm `ActuRiskRealm` (Keycloak, port 8099 : signature, iss, exp)
puis les roles du realm (`realm_access.roles`) avant de router. Les microservices ne sont pas securises un par un.

- Regles : `SecurityConfig` (WebFlux Security). Public : Swagger, /fallback, /actuator, /api/claims/hello et /slow.
  Claims : GET = jeton valide, POST = ASSURE ou ADMIN, PUT et PATCH = GESTIONNAIRE ou ADMIN, DELETE = ADMIN.
  Toutes les autres routes : jeton valide.
- `keycloakConverter` : transforme `realm_access.roles` en autorites `ROLE_...` (sans lui, hasRole renvoie 403).
- Identite transmise aux services dans l'en-tete `X-User-Name` (`UserHeaderGlobalFilter`).
- Realm importable : `Backend/keycloak/ActuRiskRealm-realm.json` : client `acturisk-client` (secret `acturisk-secret`),
  utilisateurs assure1 (ASSURE), gestionnaire1 (GESTIONNAIRE), admin1 (ADMIN, GESTIONNAIRE), mot de passe 12345.
- Pour securiser une autre route : ajouter un `pathMatchers(...)` dans `SecurityConfig` (la regle la plus precise d'abord).
- Approche B du cours (chaque service verifie aussi le jeton, @PreAuthorize) : non appliquee ici.
