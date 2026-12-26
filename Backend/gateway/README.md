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

## Securite
Toute route metier exige un jeton Keycloak (`Authorization: Bearer ...`), sinon 401.
Sans jeton : `/actuator/**`, Swagger et les documentations OpenAPI. Realm : `Backend/keycloak`.

## Load balancing
- Algorithme par defaut : observer les logs DEBUG (classe utilisee pour choisir l'instance) avec deux instances d'un meme service.
- Algorithme Random applique uniquement a policy-service : `LoadBalancerConfig` + `PolicyLoadBalancerConfig`.

## Circuit Breaker
Arreter un microservice, renvoyer plusieurs requetes vers sa route : la gateway repond
`{"message": "Service ... temporairement indisponible", "degraded": true}`.

## Lancement

Lancer d'abord Eureka, puis :

mvn spring-boot:run
