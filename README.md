# 🏥 ActuRisk - Plateforme d'Assurance Santé en Microservices

## 📝 Description du Projet
**ActuRisk** est une plateforme d'assurance santé moderne conçue selon une architecture microservices. Face aux limites d'une architecture monolithique (couplage fort, scalabilité inefficace, blocages synchrones), ce projet propose un découpage métier basé sur le Domain-Driven Design (DDD). 

Le système est composé de 5 microservices autonomes, enregistrés dans Eureka et accessibles par une API Gateway unique.

## 👥 Équipe & Rôles
**Classe / Groupe :** 4Actuariat - Groupe 7
*   **Racha Khammassi** : Responsable `billing-service` (MS1)
*   **Cyrine Boukhit** : Responsable `policy-service` (MS2)
*   **Mariem Cherif** : Responsable `claim-service` (MS3)
*   **Zeyneb Chouchene** : Responsable `risk-service` (MS4)
*   **Équipe** : Développement du `predictive-scoring-service` (MS5 - Commun)

## 🏗️ Architecture Globale
L'architecture repose sur les technologies suivantes :
*   **API Gateway** (Spring Cloud Gateway) pour le routage unique.
*   **Eureka** pour la découverte de services.
*   **Resilience4j** pour le Circuit Breaker et les réponses de repli.
*   **Spring Boot Actuator** pour la santé et les informations de chaque service.
*   **Swagger / OpenAPI** (springdoc) pour la documentation des API.

Prévu dans les prochaines étapes : **Keycloak** (identités, tokens JWT), **RabbitMQ** (événements asynchrones) et **Docker Compose** (déploiement).

### Découpage des Microservices
| Microservice | Port | Base de données | Responsabilité principale |
| :--- | :--- | :--- | :--- |
| **billing-service** (MS1) | 8081 | MySQL | Gestion des cotisations, paiements et remboursements. |
| **policy-service** (MS2) | 8082 | PostgreSQL | Gestion des formules, garanties et contrats. |
| **claim-service** (MS3) | 8083 | PostgreSQL | Déclaration et instruction des sinistres. |
| **risk-service** (MS4) | 8084 | PostgreSQL | Gestion des profils de risque des assurés. |
| **predictive-scoring-service** (MS5)| 8085 | MongoDB | Moteur prédictif ML (FastAPI/Python) pour le calcul du score. |

Infrastructure : **Eureka** sur le port 8761, **Gateway** sur le port 8090 (le port 8080 est souvent pris par Oracle sous Windows).

## 📂 Structure du Dépôt
```text
ActuRisk-4Actuariat-g7/
|-- Backend/
|   |-- eureka/                          # Eureka Server (port 8761)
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

## 🚀 Lancement
Ordre : bases de données (MySQL, PostgreSQL), puis Eureka, puis les microservices, puis la Gateway.

1. **Eureka** : `Backend/eureka` → `mvn spring-boot:run`
2. **Microservices Java** : dans chaque dossier de `Backend/microservices/` → `mvn spring-boot:run`
3. **predictive-scoring-service** : `pip install -r requirements.txt` puis `uvicorn app.main:app --reload --port 8085`
4. **Gateway** : `Backend/gateway` → `mvn spring-boot:run`

| URL | Rôle |
| --- | --- |
| http://localhost:8761 | Dashboard Eureka (les 5 services + la gateway) |
| http://localhost:8090/swagger-ui.html | Portail Swagger unifié (via la Gateway) |
| http://localhost:8090/api/contrats/hello | Exemple d'appel via la Gateway |
| http://localhost:8090/api/formules | Liste des formules via la Gateway |
| http://localhost:8082/swagger-ui.html | Swagger du policy-service |
| http://localhost:8082/actuator/health | Santé d'un service Spring (UP / DOWN) |
| http://localhost:8085/health | Santé du service Python |

## 📑 policy-service : endpoints
| Méthode | URL | Codes |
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

## 📸 Captures
- Dashboard Eureka avec tous les services enregistrés (dont deux instances d'un même service)
- `/actuator/health` d'un service, puis passage à DOWN dans Eureka quand sa base est arrêtée
- Portail Swagger unifié de la Gateway
- Réponse de repli du Circuit Breaker quand un service est arrêté
