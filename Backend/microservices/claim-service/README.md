# claim-service

Microservice de declaration et d'instruction des sinistres.

- Port : 8083 (2e instance : 8093)
- Base : PostgreSQL (`claim_db`)
- Nom dans Eureka : CLAIM-SERVICE
- Configuration : Config Server (`Backend/config-repo/claim-service*.properties`)
- Securite : Keycloak CENTRALISE a la gateway (ce service n'a aucune dependance Spring Security ; il lit l'utilisateur dans l'en-tete `X-User-Name` transmis par la gateway)
- Communication synchrone : OpenFeign -> policy-service (contrat ACTIF obligatoire)
- Communication asynchrone : RabbitMQ (`claimQueue` en emission, `policyQueue` en reception)

## Roles (appliques par la gateway, voir Backend/gateway/SecurityConfig)
| Endpoint | Acces |
| --- | --- |
| GET /api/claims, GET /api/claims/{id}, GET /api/claims/{id}/contrat | jeton valide |
| POST /api/claims | role ASSURE ou ADMIN |
| PUT, PATCH /{id}/status | role GESTIONNAIRE ou ADMIN |
| DELETE /{id} | role ADMIN |
| /hello, /slow, Swagger | public |

## Ordre de lancement (poste local)
PostgreSQL, RabbitMQ + Keycloak (`docker compose up -d rabbitmq keycloak`), Eureka, config-server,
(policy-service), claim-service, gateway.

## Docker
    mvn clean install -DskipTests
    docker compose up -d --build

Voir le guide de validation pour les commandes de test.
