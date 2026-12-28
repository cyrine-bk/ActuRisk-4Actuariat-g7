# Etape 4 : securite avec Keycloak

Keycloak delivre un jeton JWT ; la gateway puis chaque service le verifient (approche B du cours).
401 = pas de jeton valide. 403 = jeton valide, mais action interdite.

## Droits (d'apres le diagramme de cas d'utilisation)
| Action | ASSURE | GESTIONNAIRE | ACTUAIRE |
| --- | --- | --- | --- |
| Lire les formules | oui | oui | oui |
| Creer, modifier, supprimer une formule | | | oui |
| Souscrire un contrat | pour lui-meme | oui | |
| Lire les contrats et sinistres | les siens | tous | |
| Activer, suspendre, resilier, modifier un contrat | | oui | |
| Declarer un sinistre | sur ses contrats | oui | |
| Instruire, modifier, supprimer un sinistre | | oui | |

SERVICE : appels entre services (compte `predictive-scoring-service`).
ADMIN : endpoints techniques (`/actuator/refresh`, `/actuator/metrics`).
Publics : `/actuator/health`, `/actuator/info`, Swagger.

Pour un assure, `idAssure` vient du jeton (`sub`), jamais du corps de la requete.

### billing, risk et scoring
| Action | ASSURE | GESTIONNAIRE | ACTUAIRE |
| --- | --- | --- | --- |
| Lire cotisations et paiements | les siens | tous | |
| Creer une cotisation | | oui | |
| Payer une cotisation | les siennes | | |
| Creer, modifier un profil de risque | le sien | oui | |
| Supprimer un profil de risque | | oui | |
| Lire les profils de risque, evaluer un score | le sien | tous | tous |
| Lire les parametres de risque | oui | oui | oui |
| Creer, modifier, desactiver un parametre | | | oui |
| Calculer un scoring | oui | oui | oui |
| Lire, modifier, supprimer un scoring | les siens | | tous |

## Ou regarder dans le code
| Element | Fichier |
| --- | --- |
| Realm, client, roles, comptes | `Backend/keycloak/acturisk-realm.json` |
| Gateway | `gateway/.../SecurityConfig` |
| Services | `security/SecurityConfig`, `security/KeycloakRolesConverter` |
| Regles par role | `@PreAuthorize` dans les controleurs |
| Jeton transmis par OpenFeign | `FeignJetonConfig` dans claim, policy et risk |
| Adresse du realm | `config-repo/application.yml` |

## Demonstration
Demarrer Keycloak, PostgreSQL, RabbitMQ, Eureka, config-server, les services, puis la gateway.
Dans Postman, le dossier "0 - Obtenir un jeton Keycloak" change l'utilisateur de toutes les requetes.
Un jeton expire apres 5 minutes.

| N | Utilisateur | Action | Resultat attendu |
| --- | --- | --- | --- |
| 1 | aucun | `GET /api/contrats` | 401 |
| 2 | assure1 | `POST /api/formules` | 403 |
| 3 | actuaire1 | `POST /api/formules` | 201 |
| 4 | assure1 | `POST /api/contrats` sans `idAssure` | 201, `idAssure` = son identifiant |
| 5 | assure1 | `PATCH /api/contrats/{id}/statut` | 403 |
| 6 | gestionnaire1 | `PATCH /api/contrats/{id}/statut` ACTIF | 200 |
| 7 | assure2 | `POST /api/claims` sur le contrat d'assure1 | 403 |
| 8 | assure1 | `POST /api/claims` sur son contrat | 201 |
| 9 | gestionnaire1 | `PATCH /api/claims/{id}/status?status=APPROVED` | 200 |
| 10 | aucun | `GET http://localhost:8082/api/contrats` (sans gateway) | 401 |

## A savoir
- Les cinq microservices verifient le jeton, meme en acces direct.
- Les scorings crees avant n'ont pas de proprietaire : seul l'actuaire les voit.
- `POST /actuator/refresh` (etape 3) demande maintenant le jeton d'admin1.
- Les contrats crees avant avec un `idAssure` libre ne sont visibles que par le gestionnaire.

## Captures a faire
- [ ] Realm, client, roles et utilisateurs dans la console Keycloak
- [ ] Un jeton decode : `iss`, `sub`, `realm_access.roles`
- [ ] Un 401, un 403 et un 201
