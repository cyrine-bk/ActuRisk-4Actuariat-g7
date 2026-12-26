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
*   **Config Server** (Spring Cloud Config Server, port `8888`, mode `native`) : configuration centralisée de l'ensemble des microservices Java et de la Gateway depuis `config-repo/`, sans dépendance envers Eureka.
*   **API Gateway** (Spring Cloud Gateway) : point d'entrée unique et routage dynamique.
*   **Eureka** : découverte et enregistrement des services.
*   **Spring Cloud LoadBalancer** : répartition de charge entre plusieurs instances d'un même service.
*   **Resilience4j** : Circuit Breaker et réponses de repli quand un service est indisponible.
*   **Spring Boot Actuator** : santé et informations de chaque service.
*   **Swagger / OpenAPI** (springdoc) : documentation des API, avec un portail unifié sur la Gateway.
*   **Docker & Docker Compose** : conteneurisation de tous les services et bases de données (`docker-compose.yml`).
Prévu dans les prochaines étapes : **Keycloak** (identités, tokens JWT) et **RabbitMQ** (événements asynchrones).
 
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
| **Config Server** | 8888 |
| **Eureka Server** | 8761 |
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
|   |-- config-server/                   # Spring Cloud Config Server (port 8888, mode native)
|   |-- eureka/                          # Eureka Server (port 8761)
|   |-- gateway/                         # API Gateway + Circuit Breaker + Swagger unifié (port 8090)
|   |-- microservices/
|       |-- billing-service/             # MS1 (Spring Boot - MySQL, port 8081)
|       |-- policy-service/              # MS2 (Spring Boot - PostgreSQL, port 8082)
|       |-- claim-service/               # MS3 (Spring Boot - PostgreSQL, port 8083)
|       |-- risk-service/                # MS4 (Spring Boot - PostgreSQL, port 8084)
|       |-- predictive-scoring-service/  # MS5 (FastAPI Python - MongoDB, port 8085)
|-- config-repo/                         # Configuration centralisée (partagée, par service et profil docker)
|   |-- application.yml                  # Propriétés partagées (Eureka, Actuator, SpringDoc, JPA)
|   |-- application-docker.yml           # Surcharge Eureka partagée pour Docker
|   |-- gateway.yml                      # Routes Gateway, Circuit Breaker, Swagger unifié
|   |-- risk-service.yml / risk-service-docker.yml
|   |-- billing-service.yml / billing-service-docker.yml
|   |-- policy-service.yml / policy-service-docker.yml
|   |-- claim-service.yml / claim-service-docker.yml
|-- Frontend/                            # Application cliente Web
|-- Documentation/
|   |-- Presentation/                    # Support de présentation
|   |-- Diagrams/                        # Diagrammes UML, architecture, carte de contextes
|   |-- Postman/                         # Collection Postman (requêtes via la Gateway)
|-- docker-compose.yml                   # Orchestration Docker complète
|-- README.md
```

## ⚙️ Configuration Centralisée (`config-server` & `config-repo`)
Tous les services Java (`gateway`, `billing-service`, `policy-service`, `claim-service`, `risk-service`) récupèrent leur configuration au démarrage auprès du **Config Server** (`spring.config.import=configserver:${CONFIG_SERVER_URL:http://localhost:8888}`, avec `fail-fast=true`).
*   **Aucune dépendance circulaire** : `config-server` ne s'enregistre pas dans Eureka et démarre indépendamment.
*   **Secrets via variables d'environnement** : aucun mot de passe n'est écrit en dur dans `config-repo/` ; les identifiants restent injectés via `${..._DB_PASSWORD}` / `${..._DB_USER}`.
*   **Profil Docker (`SPRING_PROFILES_ACTIVE=docker`)** : bascule automatiquement les URLs vers les noms de services Docker (`eureka`, `risk-postgres`, `billing-mysql`, `policy-postgres`, `claim-postgres`).

### Exemples de requêtes vers le Config Server
```bash
curl -s http://localhost:8888/actuator/health
curl -s http://localhost:8888/application/default
curl -s http://localhost:8888/risk-service/default
curl -s http://localhost:8888/risk-service/docker
curl -s http://localhost:8888/gateway/default
```

### Mettre à jour une configuration centralisée (sans reconstruire d'image Docker)
Dans `docker-compose.yml`, `./config-repo` est monté en lecture seule (`./config-repo:/config-repo:ro`) dans `config-server`.
1. Modifiez le fichier YAML concerné dans `config-repo/` (par exemple `config-repo/risk-service.yml` ou `config-repo/gateway.yml`).
2. Redémarrez uniquement le client concerné pour qu'il recharge la configuration :
   ```bash
   docker compose restart risk-service
   ```

## 🚀 Lancement

### Option 1 : Avec Docker Compose (recommandé)
```bash
docker compose up -d --build
```
Arrêt :
```bash
docker compose down
```

### Option 2 : En local (sans Docker pour les apps)
Ordre : bases de données (MySQL, PostgreSQL, MongoDB), **Config Server**, **Eureka**, les microservices, puis la **Gateway**.

1. **Config Server** : `mvn -f Backend/config-server/pom.xml spring-boot:run`
2. **Eureka** : `mvn -f Backend/eureka/pom.xml spring-boot:run`
3. **Microservices Java** (définir les mots de passe DB en variables d'environnement, ex. `RISK_DB_PASSWORD=postgres`, `POLICY_DB_PASSWORD=postgres`, `CLAIM_DB_PASSWORD=postgres`) :
   `mvn -f Backend/microservices/<service>/pom.xml spring-boot:run`
4. **predictive-scoring-service** : `pip install -r requirements.txt` puis `uvicorn app.main:app --reload --port 8085`
5. **Gateway** : `mvn -f Backend/gateway/pom.xml spring-boot:run`
Pour lancer une deuxième instance d'un service (load balancing), ajouter `-Dserver.port=<autre port>` (exemple : `-Dserver.port=8094` pour `risk-service`).

| URL | Rôle |
| --- | --- |
| http://localhost:8888/actuator/health | Santé du Config Server |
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
