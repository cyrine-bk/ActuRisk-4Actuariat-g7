# 🏥 ActuRisk - Plateforme d'Assurance Santé en Microservices
 
## 📝 Description du Projet
**ActuRisk** est une plateforme d'assurance santé conçue selon une architecture microservices. Face aux limites d'une architecture monolithique (couplage fort, scalabilité inefficace, blocages synchrones), le projet propose un découpage métier basé sur le Domain-Driven Design (DDD).
 
Le système est composé de 5 microservices autonomes, chacun avec sa propre base de données, enregistrés dans Eureka et accessibles par une API Gateway unique.
 
## 👥 Équipe & Rôles
**Classe / Groupe :** 4Actuariat - Groupe 7
*   **Racha Khammassi** : Responsable `claim-service` (MS3)
*   **Cyrine Boukhit** : Responsable `policy-service` (MS2)
*   **Mariem Cherif** : Responsable `billing-service` (MS1)
*   **Zeyneb Chouchene** : Responsable `risk-service` (MS4)
*   **Équipe** : Développement du `predictive-scoring-service` (MS5 - Commun)

## 🏗️ Architecture Globale
L'architecture repose sur les technologies suivantes :
*   **Config Server** (Spring Cloud Config Server, port `8888`, mode `native`) : configuration centralisée de l'ensemble des microservices Java et de la Gateway depuis `config-repo/`, sans dépendance envers Eureka.
*   **API Gateway** (Spring Cloud Gateway) : point d'entrée unique, routage dynamique et validation JWT Keycloak.
*   **Eureka** : découverte et enregistrement des services.
*   **Spring Cloud LoadBalancer** : répartition de charge entre plusieurs instances d'un même service.
*   **Resilience4j** : Circuit Breaker et réponses de repli quand un service est indisponible.
*   **Keycloak** (port `8180`, realm `acturisk`) : authentification OIDC/JWT et contrôle d'accès par rôles (`ASSURE`, `GESTIONNAIRE`, `ACTUAIRE`, `ADMIN`).
*   **OpenFeign & RabbitMQ** (ports `5672` / `15672`) : communication synchrone (propagation du jeton Bearer entre `claim-service` et `policy-service`) et événements asynchrones.
*   **Spring Boot Actuator** : santé, informations et rafraîchissement à chaud (`/actuator/refresh`).
*   **Swagger / OpenAPI** (springdoc) : documentation des API, avec un portail unifié sur la Gateway.
*   **Docker & Docker Compose** : conteneurisation complète de tous les services, bases de données, Keycloak et RabbitMQ (`docker-compose.yml`).
 
### Découpage des Microservices
| Microservice | Port | Base de données | Responsabilité principale |
| :--- | :--- | :--- | :--- |
| **billing-service** (MS1) | 8081 | MySQL | Gestion des cotisations, paiements et remboursements. |
| **policy-service** (MS2) | 8082 | PostgreSQL | Gestion des formules, garanties et contrats. |
| **claim-service** (MS3) | 8083 | PostgreSQL | Déclaration et instruction des sinistres. |
| **risk-service** (MS4) | 8084 | PostgreSQL | Gestion des profils de risque des assurés. |
| **predictive-scoring-service** (MS5) | 8085 | MongoDB | Moteur prédictif (FastAPI/Python) pour le calcul du score. |
 
| Infrastructure | Port |
| :--- | :--- |
| **Config Server** | 8888 |
| **Eureka Server** | 8761 |
| **API Gateway** | 8090 |
| **Keycloak** | 8180 |
| **RabbitMQ (AMQP / UI)** | 5672 / 15672 |
 
### Routage par la Gateway
Toutes les requêtes passent par `http://localhost:8090`, puis la Gateway les redirige vers le bon microservice grâce à Eureka. Toute route métier exige un jeton JWT Keycloak valide (`Authorization: Bearer <token>`).
 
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
|   |-- gateway/                         # API Gateway + Sécurité JWT + Circuit Breaker + Swagger unifié (port 8090)
|   |-- keycloak/                        # Realm acturisk (rôles, client, comptes de démo)
|   |-- .env.example                     # Exemple de variables d'environnement Docker
|   |-- microservices/
|       |-- billing-service/             # MS1 (Spring Boot - MySQL, port 8081)
|       |-- policy-service/              # MS2 (Spring Boot - PostgreSQL, port 8082)
|       |-- claim-service/               # MS3 (Spring Boot - PostgreSQL, port 8083)
|       |-- risk-service/                # MS4 (Spring Boot - PostgreSQL, port 8084)
|       |-- predictive-scoring-service/  # MS5 (FastAPI Python - MongoDB, port 8085)
|-- config-repo/                         # Configuration centralisée (partagée, par service et profil docker)
|   |-- application.yml                  # Propriétés partagées (Eureka, Keycloak issuer-uri, Actuator, SpringDoc, JPA)
|   |-- application-docker.yml           # Surcharges Docker partagées (Eureka + Keycloak JWK Set URI)
|   |-- gateway.yml                      # Routes Gateway, Circuit Breaker, Swagger unifié
|   |-- risk-service.yml / risk-service-docker.yml
|   |-- billing-service.yml / billing-service-docker.yml
|   |-- policy-service.yml / policy-service-docker.yml
|   |-- claim-service.yml / claim-service-docker.yml
|   |-- predictive-scoring.yml / predictive-scoring-docker.yml
|-- Frontend/                            # Application React + Nginx (port 3000 en Docker, 5173 en dev)
|-- Documentation/
|   |-- Presentation/                    # Support de présentation
|   |-- Diagrams/                        # Diagrammes UML, architecture, carte de contextes
|   |-- Postman/                         # Collection Postman (requêtes via la Gateway + Keycloak)
|   |-- Suivi/                           # Notes d'étapes (OpenFeign, RabbitMQ, Config Server, Keycloak, Docker)
|-- docker-compose.yml                   # Orchestration Docker complète (16 conteneurs)
|-- README.md
```

## ⚙️ Configuration Centralisée (`config-server` & `config-repo`)
La gateway et les cinq microservices (y compris `predictive-scoring`, en Python) récupèrent leur configuration au démarrage auprès du **Config Server** (`spring.config.import=configserver:${CONFIG_SERVER_URL:http://localhost:8888}`, avec `fail-fast=true`).
*   **Aucune dépendance circulaire** : `config-server` ne s'enregistre pas dans Eureka et démarre indépendamment.
*   **Secrets via variables d'environnement** : aucun mot de passe n'est écrit en dur dans `config-repo/` ; les identifiants DB et RabbitMQ restent injectés via variables d'environnement (`${..._DB_PASSWORD}`, `${RABBITMQ_PASSWORD}`).
*   **Profil Docker (`SPRING_PROFILES_ACTIVE=docker`)** : bascule automatiquement les URLs vers les noms de services Docker (`eureka`, `keycloak`, `rabbitmq`, `risk-postgres`, `billing-mysql`, `policy-postgres`, `claim-postgres`).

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
2. Redémarrez le client concerné (ou appelez `POST /actuator/refresh` avec le jeton `admin1` pour les propriétés `@RefreshScope`) :
   ```bash
   docker compose restart risk-service
   ```

## 🚀 Lancement

Le [tableau de bord React](Frontend/README.md) fonctionne soit via Docker Compose sur **[http://localhost:3000](http://localhost:3000)** (servi par Nginx avec reverse-proxy `/api` vers la Gateway), soit en développement local sur **[http://localhost:5173](http://localhost:5173)**.

### Option 1 : Avec Docker Compose (stack complète, recommandé)
```bash
docker compose up -d --build
```
Si le volume Keycloak existait déjà avant l'ajout ou la mise à jour du client `acturisk-frontend`, exécuter une fois :
```bash
python3 Backend/keycloak/add-frontend.py
```
Arrêt (conserve les volumes de données) :
```bash
docker compose down
```

### Option 2 : En local (sans Docker pour les apps)
Ordre : bases de données (MySQL, PostgreSQL, MongoDB), **RabbitMQ**, **Keycloak** (`--http-port=8180`), **Config Server**, **Eureka**, les microservices, la **Gateway**, puis le **Frontend**.

1. **Config Server** : `mvn -f Backend/config-server/pom.xml spring-boot:run`
2. **Eureka** : `mvn -f Backend/eureka/pom.xml spring-boot:run`
3. **Microservices Java** (définir les mots de passe DB en variables d'environnement, ex. `RISK_DB_PASSWORD=postgres`) :
   `mvn -f Backend/microservices/<service>/pom.xml spring-boot:run`
4. **predictive-scoring-service** : `pip install -r requirements.txt` puis `uvicorn app.main:app --reload --port 8085`
5. **Gateway** : `mvn -f Backend/gateway/pom.xml spring-boot:run`
6. **Frontend (dev Vite)** : `cd Frontend && npm ci && npm run dev` (disponible sur `http://localhost:5173`, proxy `/api` vers `http://127.0.0.1:8090` ; `VITE_KEYCLOAK_URL` vaut `http://localhost:8180` par défaut).
Pour lancer une deuxième instance d'un service (load balancing), ajouter `-Dserver.port=<autre port>` (exemple : `-Dserver.port=8094` pour `risk-service`).

| URL | Rôle |
| --- | --- |
| http://localhost:3000 | Frontend React (Docker / Nginx) |
| http://localhost:5173 | Frontend React (dev Vite local) |
| http://localhost:8888/actuator/health | Santé du Config Server |
| http://localhost:8761 | Dashboard Eureka (les microservices et la gateway) |
| http://localhost:8180 | Console Keycloak (realm `acturisk`, `admin` / `admin`) |
| http://localhost:15672 | Interface RabbitMQ (`guest` / `guest`) |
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
