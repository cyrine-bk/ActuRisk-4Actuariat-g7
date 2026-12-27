# billing-service

Microservice de gestion des cotisations, paiements et remboursements.

- Port : 8081
- Base : MySQL (billing_db)
- Nom dans Eureka : BILLING-SERVICE

| URL | Role |
| --- | --- |
| http://localhost:8081/api/cotisations/hello | Test direct |
| http://localhost:8080/api/cotisations/hello | Test via la gateway |
| http://localhost:8081/swagger-ui.html | Swagger |
| http://localhost:8081/actuator/health | Sante (UP / DOWN) |
| http://localhost:8081/actuator/info | Informations du service |
| http://localhost:8081/actuator/metrics | Metriques |

## Prerequis
MySQL lance sur localhost:3306 (XAMPP ou WAMP), utilisateur `root` sans mot de passe.
La base `billing_db` est creee automatiquement au premier demarrage.

## Lancement
Ordre : base de donnees, Eureka, puis ce service.

mvn spring-boot:run

Deuxieme instance (load balancing) : IntelliJ > Run > Edit Configurations > Copy Configuration,
puis Modify options > Add VM options : `-Dserver.port=8091`

## Configuration et securite
- Configuration : Config Server (8888), fichiers `application.properties` et `billing-service.properties` de `Backend/config-repo`.
  Sans Config Server, le service ne demarre pas.
- Securite : jeton Keycloak obligatoire (realm `acturisk`, 8180), sauf sante, informations et Swagger.
  Droits par role : `Documentation/Suivi/04-keycloak.md`.

Variables : `BILLING_DB_USER` (root), `BILLING_DB_PASSWORD` (vide).
