# claim-service

Microservice de declaration et d'instruction des sinistres.

- Port : 8083
- Base : PostgreSQL (claim_db)
- Nom dans Eureka : CLAIM-SERVICE

| URL | Role |
| --- | --- |
| http://localhost:8083/api/claims/hello | Test direct |
| http://localhost:8090/api/claims/hello | Test via la gateway |
| http://localhost:8083/swagger-ui.html | Swagger |
| http://localhost:8083/actuator/health | Sante (UP / DOWN) |
| http://localhost:8083/actuator/info | Informations du service |
| http://localhost:8083/actuator/metrics | Metriques |

## Appels vers policy-service (OpenFeign)
| Moment | Appel | Regle |
| --- | --- | --- |
| Declaration | GET /api/contrats/{id} | Le contrat doit exister (404) et etre ACTIF (409) |
| Approbation | GET /api/contrats/{id} puis GET /api/formules/{id} | Montant reclame x taux, limite au reste du plafond annuel |

policy-service arrete : 503. Reponse illisible : 502.
`typeSoin` est obligatoire : HOSPITALISATION, CONSULTATION, OPTIQUE ou DENTAIRE.
Si `approvedAmount` est fourni a l'approbation, il remplace le montant calcule.

## Evenements RabbitMQ (exchange `acturisk.events`)
| Sens | Cle | Quand / effet |
| --- | --- | --- |
| Publie | sinistre.approuve | Un sinistre est approuve (une seule fois) |
| Consomme | contrat.resilie | Affiche une notification avec le nombre de sinistres a instruire (file `claim.contrat-resilie`) |

## Prerequis
RabbitMQ lance sur localhost:5672 (guest / guest).
PostgreSQL lance sur localhost:5432, utilisateur `postgres`, mot de passe `postgres`.
Creer la base `claim_db` dans pgAdmin avant le premier lancement.

## Configuration
Elle vient du Config Server (8888) : fichiers `application.properties` et `claim-service.properties`
de `Backend/config-repo`. Sans Config Server, le service ne demarre pas.

## Lancement
Ordre : base de donnees, RabbitMQ, Eureka, config-server, puis ce service.

mvn spring-boot:run

Deuxieme instance (load balancing) : IntelliJ > Run > Edit Configurations > Copy Configuration,
puis Modify options > Add VM options : `-Dserver.port=8093`
