# Etape 1 : communication synchrone avec OpenFeign

claim-service interroge policy-service, car il a besoin de la reponse pour decider :
le contrat est-il actif ? quel est le taux de couverture ?

## Ou regarder dans le code (claim-service)
| Element | Fichier |
| --- | --- |
| Activation | `ClaimServiceApplication` (`@EnableFeignClients`) |
| Client declaratif | `client/PolicyClient` |
| DTO distants | `dto/ContratDto`, `FormuleDto`, `GarantieDto` |
| Regles metier | `service/ClaimService` |
| Erreurs 404 / 409 / 502 / 503 | `exception/GlobalExceptionHandler` |
| Delais et logs Feign | `Backend/config-repo/claim-service.properties` |
| Tests | `ClaimPolicyFeignTest` |

## Demonstration
Demarrer PostgreSQL, RabbitMQ, Eureka, config-server, policy-service, claim-service, puis la gateway (8090).

| N | Action | Resultat attendu |
| --- | --- | --- |
| 1 | `POST /api/formules` avec une garantie DENTAIRE (80 %, plafond 500) | 201 |
| 2 | `POST /api/contrats` sur cette formule | 201, statut BROUILLON |
| 3 | `POST /api/claims` sur ce contrat | 409, contrat non actif |
| 4 | `PATCH /api/contrats/{id}/statut` avec `{"statut":"ACTIF"}` | 200 |
| 5 | `POST /api/claims`, montant 450, DENTAIRE | 201 |
| 6 | `PATCH /api/claims/{id}/status?status=APPROVED` | 200, montant approuve 360 |
| 7 | `POST /api/claims` avec un policyId inexistant | 404 |
| 8 | Arreter policy-service, puis `POST /api/claims` | 503 |

## Captures a faire
- [ ] Eureka avec POLICY-SERVICE et CLAIM-SERVICE
- [ ] Un 201, un 409, un 404 et un 503 dans Postman
- [ ] Console de claim-service : `---> GET http://policy-service/api/contrats/1`
