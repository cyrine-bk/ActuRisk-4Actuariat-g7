# 🏥 ActuRisk - Plateforme d'Assurance Santé en Microservices
 
## 📝 Description du Projet
**ActuRisk** est une plateforme d'assurance santé conçue selon une architecture microservices. Face aux limites d'une architecture monolithique (couplage fort, scalabilité inefficace, blocages synchrones), le projet propose un découpage métier basé sur le Domain-Driven Design (DDD).
 
Le système est composé de 5 microservices autonomes, chacun avec sa propre base de données, enregistrés dans Eureka et accessibles par une API Gateway unique.
 
## 👥 Équipe & Rôles
**Classe / Groupe :** 4Actuariat - Groupe 7
*   **Racha Khammassi** : Responsable `billing-service` (MS1)
*   **Cyrine Boukhit** : Responsable `policy-service` (MS2)
*   **Mariem Cherif** : Responsable `claim-service` (MS3)
*   **Zeyneb Chouchene** : Responsable `risk-service` (MS4)
*   **Équipe** : Développement du `predictive-scoring-service` (MS5 - Commun)
## 🏗️ Architecture Globale
L'architecture repose sur les technologies suivantes :
*   **API Gateway** (Spring Cloud Gateway) : point d'entrée unique et routage dynamique.
*   **Eureka** : découverte et enregistrement des services.
*   **Spring Cloud LoadBalancer** : répartition de charge entre plusieurs instances d'un même service.
*   **Resilience4j** : Circuit Breaker et réponses de repli quand un service est indisponible.
*   **Spring Boot Actuator** : santé et informations de chaque service.
*   **Swagger / OpenAPI** (springdoc) : documentation des API, avec un portail unifié sur la Gateway.
Prévu dans les prochaines étapes : **Keycloak** (identités, tokens JWT), **RabbitMQ** (événements asynchrones) et **Docker Compose** (déploiement).
 
### Découpage des Microservices
| Microservice | Port | Base de données | Responsabilité principale |
| :--- | :--- | :--- | :--- |
| **billing-service** (MS1) | 8081 | MySQL | Gestion des cotisations, paiements et remboursements. |
| **policy-service** (MS2) | 8082 | PostgreSQL | Gestion des formules, garanties et contrats. |
| **claim-service** (MS3) | 8083 | PostgreSQL | Déclaration et instruction des sinistres. |
| **risk-service** (MS4) | 8084 | PostgreSQL | Gestion des profils de risque des assurés. |
| **predictive-scoring-service** (MS5) | 8085 | MongoDB | Moteur prédictif ML (FastAPI/Python) pour le calcul du score. |
 
| Infrastructure | Port |
| :--- | :--- |
| **Eureka Server** | 8761 |
| **Config Server** | 8888 |
| **API Gateway** | 8090 |
 
### Routage par la Gateway
Toutes les requêtes passent par `http://localhost:8090`, puis la Gateway les redirige vers le bon microservice grâce à Eureka.
 
| Chemin | Microservice |
| :--- | :--- |
| `/api/cotisations/**`, `/api/paiements/**` | billing-service |
| `/api/formules/**`, `/api/contrats/**` | policy-service |
| `/api/claims/**` | claim-service |
| `/api/risk-profiles/**`, `/api/risk-parameters/**` | risk-service |
| `/api/scoring/**` | predictive-scoring-service |
 
Chaque route est protégée par un Circuit Breaker : si le microservice est arrêté, la Gateway renvoie une réponse de repli (`/fallback/{service}`) au lieu d'une erreur.
 
## 📂 Structure du Dépôt
```text
ActuRisk-4Actuariat-g7/
|-- Backend/
|   |-- eureka/                          # Eureka Server (port 8761)
|   |-- config-server/                   # Config Server (port 8888)
|   |-- config-repo/                     # Configuration de policy-service et claim-service
|   |-- gateway/                         # API Gateway + Circuit Breaker + Swagger unifié (port 8090)
|   |-- microservices/
|       |-- billing-service/             # MS1 (Spring Boot - MySQL, port 8081)
|       |-- policy-service/              # MS2 (Spring Boot - PostgreSQL, port 8082)
|       |-- claim-service/               # MS3 (Spring Boot - PostgreSQL, port 8083)
|       |-- risk-service/                # MS4 (Spring Boot - PostgreSQL, port 8084)
|       |-- predictive-scoring-service/  # MS5 (FastAPI Python - MongoDB, port 8085)
|-- Frontend/                            # Application cliente Web
|-- Documentation/
|   |-- Presentation/                    # Support de présentation
|   |-- Diagrams/                        # Diagrammes UML, architecture, carte de contextes
|   |-- Postman/                         # Collection Postman (requêtes via la Gateway)
|-- README.md
```
 
Chaque microservice possède son propre `README.md` qui détaille ses endpoints, son modèle de données et ses règles métier.
 
## 🚀 Lancement
Avec Docker (gateway, policy-service, claim-service et leur infrastructure) : `cd Backend` puis `docker compose up --build -d`. Details : `Documentation/Suivi/05-docker.md`.

Sans Docker :
Ordre : bases de données (MySQL, PostgreSQL, MongoDB), RabbitMQ, puis Eureka, puis le Config Server (requis par policy-service et claim-service), puis les microservices, puis la Gateway.
 
1. **Eureka** : `Backend/eureka` → `mvn spring-boot:run`
2. **Microservices Java** : dans chaque dossier de `Backend/microservices/` → `mvn spring-boot:run`
3. **predictive-scoring-service** : `pip install -r requirements.txt` puis `uvicorn app.main:app --reload --port 8085`
4. **Gateway** : `Backend/gateway` → `mvn spring-boot:run`
Pour lancer une deuxième instance d'un service (load balancing), ajouter dans IntelliJ l'option VM `-Dserver.port=<autre port>` (exemple : `-Dserver.port=8092` pour policy-service).
 
| URL | Rôle |
| --- | --- |
| http://localhost:8761 | Dashboard Eureka (les microservices et la gateway) |
| http://localhost:8090/swagger-ui.html | Portail Swagger unifié (via la Gateway) |
| http://localhost:808X/swagger-ui.html | Swagger d'un microservice Java (8081 à 8084) |
| http://localhost:808X/actuator/health | Santé d'un microservice Java (UP / DOWN) |
| http://localhost:8085/health | Santé du service Python |
 
## 📸 Captures
Les captures de chaque microservice sont regroupées par service dans le dossier partagé de l'équipe :
- Dashboard Eureka avec les services enregistrés (dont deux instances d'un même service)
- Routage dynamique et load balancing via la Gateway
- Réponse de repli du Circuit Breaker quand un service est arrêté, puis retour du service
- `/actuator/health` et `/actuator/info`
- Tests CRUD dans Swagger (succès et cas d'erreur)
