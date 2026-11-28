# policy-service

Microservice de gestion des formules, garanties et contrats.

- Port : 8082
- Base : PostgreSQL (policy_db)
- Nom dans Eureka : POLICY-SERVICE

| URL | Role |
| --- | --- |
| http://localhost:8082/api/contrats/hello | Test direct |
| http://localhost:8080/api/contrats/hello | Test via la gateway |
| http://localhost:8082/swagger-ui.html | Swagger |
| http://localhost:8082/actuator/health | Sante (UP / DOWN) |
| http://localhost:8082/actuator/info | Informations du service |
| http://localhost:8082/actuator/metrics | Metriques |

## Prerequis
PostgreSQL lance sur localhost:5432, utilisateur `postgres`, mot de passe `postgres`.
Creer la base `policy_db` dans pgAdmin avant le premier lancement.

## Lancement
Ordre : base de donnees, Eureka, puis ce service.

mvn spring-boot:run

Deuxieme instance (load balancing) : IntelliJ > Run > Edit Configurations > Copy Configuration,
puis Modify options > Add VM options : `-Dserver.port=8092`
