# claim-service

Microservice de declaration et d'instruction des sinistres.

- Port : 8083
- Base : PostgreSQL (claim_db)
- Nom dans Eureka : CLAIM-SERVICE

| URL | Role |
| --- | --- |
| http://localhost:8083/api/claims/hello | Test direct |
| http://localhost:8080/api/claims/hello | Test via la gateway |
| http://localhost:8083/swagger-ui.html | Swagger |
| http://localhost:8083/actuator/health | Sante (UP / DOWN) |
| http://localhost:8083/actuator/info | Informations du service |
| http://localhost:8083/actuator/metrics | Metriques |

## Prerequis
PostgreSQL lance sur localhost:5432, utilisateur `postgres`, mot de passe `postgres`.
Creer la base `claim_db` dans pgAdmin avant le premier lancement.

## Lancement
Ordre : base de donnees, Eureka, puis ce service.

mvn spring-boot:run

Deuxieme instance (load balancing) : IntelliJ > Run > Edit Configurations > Copy Configuration,
puis Modify options > Add VM options : `-Dserver.port=8093`
