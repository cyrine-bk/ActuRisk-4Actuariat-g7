# policy-service

Microservice de gestion des formules, garanties et contrats (MS2).

- Port : 8082 (deuxieme instance : 8092)
- Base : PostgreSQL (`policy_db`)
- Nom dans Eureka : POLICY-SERVICE
- Responsable : Cyrine Boukhit

## Organisation du code
| Package | Contenu |
| --- | --- |
| entity | Formule, Garantie, Contrat, TypeSoin, StatutContrat |
| dto | Requetes et reponses (records) avec validation |
| mapper | Conversion entite <-> DTO (PolicyMapper) |
| repository | FormuleRepository, ContratRepository |
| service | Regles metier (FormuleService, ContratService) |
| controller | FormuleController, ContratController, HelloController |
| exception | Erreurs 400 / 404 / 409 au format ProblemDetail |
| config | Informations OpenAPI |

## Modele
- Une **formule** (nom unique, prime de base) contient une ou plusieurs **garanties**
  (type de soin, taux de couverture, plafond annuel).
- Un **contrat** est souscrit par un assure (identifiant Keycloak) sur une formule.
  Il est cree en `BROUILLON`, avec un numero genere et une prime egale a la prime de base de la formule.

Cycle de vie du contrat :

| Statut actuel | Statuts possibles |
| --- | --- |
| BROUILLON | ACTIF, RESILIE |
| ACTIF | SUSPENDU, RESILIE |
| SUSPENDU | ACTIF, RESILIE |
| RESILIE | aucun |

Regles :
- une formule utilisee par un contrat ne peut pas etre supprimee (409) ;
- seul un contrat en BROUILLON peut etre supprime, sinon on le resilie (409) ;
- un contrat RESILIE ne peut plus etre modifie (409) ;
- la date de fin doit etre apres la date de debut (400).

## Endpoints
| Methode | URL | Codes |
| --- | --- | --- |
| GET | /api/formules | 200 |
| GET | /api/formules/{id} | 200, 404 |
| POST | /api/formules | 201, 400, 409 |
| PUT | /api/formules/{id} | 200, 400, 404, 409 |
| DELETE | /api/formules/{id} | 204, 404, 409 |
| GET | /api/contrats?idAssure=&statut= | 200 |
| GET | /api/contrats/{id} | 200, 404 |
| POST | /api/contrats | 201, 400, 404 |
| PUT | /api/contrats/{id} | 200, 400, 404, 409 |
| PATCH | /api/contrats/{id}/statut | 200, 400, 404, 409 |
| DELETE | /api/contrats/{id} | 204, 404, 409 |
| GET | /api/contrats/hello | 200 (test de demarrage) |

## Exemples
Creer une formule (`POST /api/formules`) :
```json
{
  "nom": "Confort",
  "primeDeBase": 45.00,
  "description": "Formule intermediaire avec optique et dentaire",
  "garanties": [
    { "typeSoin": "HOSPITALISATION", "tauxCouverture": 100, "plafondAnnuel": 10000 },
    { "typeSoin": "OPTIQUE", "tauxCouverture": 70, "plafondAnnuel": 300 }
  ]
}
```

Souscrire un contrat (`POST /api/contrats`) :
```json
{
  "idAssure": "a1b2c3d4-assure-01",
  "formuleId": 1,
  "dateDebut": "2026-12-01",
  "dateFin": "2027-11-30"
}
```

Changer le statut (`PATCH /api/contrats/1/statut`) :
```json
{ "statut": "ACTIF" }
```

## URLs utiles
| URL | Role |
| --- | --- |
| http://localhost:8082/swagger-ui.html | Swagger |
| http://localhost:8082/api/contrats/hello | Test direct |
| http://localhost:8090/api/contrats/hello | Test via la gateway |
| http://localhost:8090/api/formules | Formules via la gateway |
| http://localhost:8082/actuator/health | Sante (UP / DOWN) |
| http://localhost:8082/actuator/info | Informations du service |
| http://localhost:8082/actuator/metrics | Metriques |

## Evenements RabbitMQ (exchange `acturisk.events`)
| Sens | Cle | Quand / effet |
| --- | --- | --- |
| Publie | contrat.active | Le contrat devient ACTIF (`ancienStatut` : BROUILLON ou SUSPENDU) |
| Publie | contrat.resilie | Le contrat devient RESILIE |
| Consomme | cotisation.impayee | Le contrat ACTIF passe a SUSPENDU (file `policy.cotisation-impayee`) |

## Prerequis
RabbitMQ lance sur localhost:5672 (guest / guest).
PostgreSQL lance sur localhost:5432, utilisateur `postgres`, mot de passe `postgres`.
Creer la base `policy_db` dans pgAdmin avant le premier lancement.
Les tables `formule`, `garantie` et `contrat` sont creees automatiquement (`ddl-auto=update`).

## Configuration
Elle vient du Config Server (8888) : fichiers `application.properties` et `policy-service.properties`
de `Backend/config-repo`. Sans Config Server, le service ne demarre pas.

## Lancement
Ordre : base de donnees, RabbitMQ, Eureka, config-server, puis ce service.

```
mvn spring-boot:run
```

Deuxieme instance (load balancing) : IntelliJ > Run > Edit Configurations > Copy Configuration,
puis Modify options > Add VM options : `-Dserver.port=8092`
