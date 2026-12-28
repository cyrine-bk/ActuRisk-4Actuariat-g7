# Etape 3 : configuration centralisee avec Spring Cloud Config

La gateway et les cinq microservices lisent leur configuration au demarrage sur http://localhost:8888.

## Fichiers (`config-repo`, a la racine du depot)
| Fichier | Lu par |
| --- | --- |
| `application.yml` | tous les services connectes |
| `application-docker.yml` | tous, avec le profil docker |
| `billing-service.yml`, `policy-service.yml`, `claim-service.yml`, `risk-service.yml`, `predictive-scoring.yml` | le service du meme nom |
| les memes avec `-docker.yml` | le service, avec le profil docker |
| `gateway.yml` | la gateway (routes, Circuit Breaker, Swagger) |

Le plus precis gagne : service-docker > application-docker > service > application.
Une option de ligne de commande (`-Dserver.port=8092`) l'emporte sur le Config Server.

## Choix
- Backend `native` (dossier local).
- Pas de `optional:` : sans Config Server, le service s'arrete avec une erreur claire apres environ 25 s
  au lieu de demarrer a moitie configure.
- Mots de passe hors du depot : ils restent dans le service, modifiables par `POLICY_DB_PASSWORD`, `CLAIM_DB_PASSWORD`,
  `RABBITMQ_USER`, `RABBITMQ_PASSWORD`.
- Adresse du serveur modifiable par `CONFIG_SERVER_URL` (a utiliser dans Docker,
  a la place de `SPRING_CONFIG_IMPORT` de l'atelier).
- Bases : `BILLING_DB_USER` / `BILLING_DB_PASSWORD` (MySQL), `RISK_DB_USER` / `RISK_DB_PASSWORD` (PostgreSQL).
- Le service Python n'a pas de client Spring : `app/config.py` lit `/predictive-scoring/default` en HTTP
  et remplace lui-meme les `${VARIABLE:defaut}`.

## Demonstration
Fermer Jupyter Notebook (il utilise aussi le port 8888).
Demarrer PostgreSQL, RabbitMQ, Eureka, config-server, policy-service, claim-service.

| N | Action | Resultat attendu |
| --- | --- | --- |
| 1 | Ouvrir http://localhost:8888/claim-service/default | 2 sources : claim-service, application |
| 2 | Ouvrir http://localhost:8888/claim-service/docker | 4 sources, docker en premier |
| 3 | Resilier un contrat | Console de claim-service : `NOTIFICATION : contrat ...` |
| 4 | Changer `acturisk.notification.prefix` dans `config-repo/claim-service.yml` | Rien ne change encore |
| 5 | `POST http://localhost:8083/actuator/refresh` (jeton d'admin1 depuis l'etape 4) | `["acturisk.notification.prefix"]` |
| 6 | Resilier un autre contrat | Nouveau prefixe, sans redemarrage |

`server.port` et la base de donnees demandent toujours un redemarrage.

## Captures a faire
- [ ] `/claim-service/default` et `/claim-service/docker`
- [ ] Reponse de `/actuator/refresh`, et la notification avant / apres
