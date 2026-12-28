# risk-service

Microservice de gestion des profils de risque des assurés et des paramètres de risque (MS4).

- Port : `8084` (deuxième instance : `8094`)
- Base : PostgreSQL (`risk_db`, utilisateur `postgres`, mot de passe `postgres`)
- Nom dans Eureka : `RISK-SERVICE`
- Stack : Java 17, Spring Boot 3.5.6, Spring Cloud 2025.0.0, Springdoc 2.8.9
- Responsable : Zeyneb Chouchene

## Identité des assurés

Le service conserve une projection minimale dans `identite_assure`, créée au démarrage par Hibernate. Elle sert uniquement à l’affichage. Les contrôles de propriété et le calcul du score utilisent toujours `idAssure`.

| Requête | Accès et données |
| --- | --- |
| `PUT /api/risk-profiles/identities/me` | ASSURE. Sans corps. Actualise uniquement la ligne du `sub` authentifié avec `given_name`, `family_name` et `preferred_username` du jeton validé. |
| `GET /api/risk-profiles/identities/insured` | GESTIONNAIRE peut choisir les assurés synchronisés, y compris pour créer un premier profil. ACTUAIRE voit uniquement ceux qui ont un profil. |

La projection est actualisée à la connexion au frontend. Un utilisateur qui ne s’est jamais connecté n’y figure pas. Elle ne suit pas automatiquement les suppressions de comptes Keycloak et ne sert jamais à autoriser une opération. Aucun accès à l’API d’administration Keycloak n’est nécessaire.

## Variables d’environnement

| Variable | Valeur par défaut | Usage |
| --- | --- | --- |
| `RISK_DB_HOST` | `127.0.0.1` | Hôte PostgreSQL vu par le service |
| `RISK_DB_PORT` | `5432` | Port PostgreSQL publié sur l’hôte |
| `RISK_DB_NAME` | `risk_db` | Nom de la base |
| `RISK_DB_USER` | `postgres` | Utilisateur PostgreSQL |
| `RISK_DB_PASSWORD` | `postgres` | Mot de passe de développement |
| `RISK_SERVICE_PORT` | `8084` | Port HTTP du service |
| `EUREKA_CLIENT_ENABLED` | `true` | Inscription du service dans Eureka |
| `EUREKA_SERVER_URL` | `http://localhost:8761/eureka/` | URL du registre Eureka |
| `RISK_DEMO_ENABLED` | `true` | Ajout des paramètres de démonstration absents |

## Prérequis & Base de données

PostgreSQL doit écouter sur `127.0.0.1:5432` avec la base `risk_db` et les identifiants `postgres` / `postgres`. Les tables `profil_risque` et `parametre_risque` sont créées automatiquement au démarrage (`ddl-auto: update`).

Utilisez **soit** votre PostgreSQL local, **soit** Docker Compose (pas les deux sur le port `5432`) :

- **PostgreSQL local (pgAdmin)** : créez la base `risk_db` avec l’utilisateur `postgres` et le mot de passe `postgres`. Dans pgAdmin : hôte `127.0.0.1`, port `5432`, base de maintenance `risk_db`.
- **Docker Compose** (depuis `Backend/microservices/risk-service`) :
  ```sh
  docker compose up -d --wait
  ```
  *(Si un volume `risk_pgdata` existe avec d’anciens identifiants, réinitialisez-le une fois avec `docker compose down -v && docker compose up -d --wait`.)*

## Lancement

Ordre recommandé : base de données PostgreSQL (`5432`), `Backend/eureka` (`8761`), `Backend/microservices/risk-service` (`8084`), puis `Backend/gateway` (`8090`).

1. **Eureka** (dans `Backend/eureka`) :
   ```sh
   mvn spring-boot:run
   ```
2. **Instance 1 de `risk-service`** (dans `Backend/microservices/risk-service`, port `8084`) :
   ```sh
   mvn spring-boot:run
   ```
3. **Instance 2 de `risk-service` (Load Balancing, port `8094`)** :
   - Dans IntelliJ IDEA : `Run > Edit Configurations > Copy Configuration` (cocher `Allow multiple instances` dans `Modify options`), puis ajouter dans `VM options` : `-Dserver.port=8094` (ou dans `Program arguments` : `--server.port=8094`).
   - En terminal :
     ```sh
     mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8094"
     ```
4. **Gateway** (dans `Backend/gateway`, port `8090`) :
   ```sh
   mvn spring-boot:run
   ```

## Endpoints

| Méthode | Chemin | Codes | Description |
| --- | --- | --- | --- |
| `GET` | `/api/risk-profiles/hello` | `200` | Vérifie la disponibilité et le port de l’instance |
| `GET` | `/api/risk-profiles` | `200` | Liste tous les profils de risque |
| `POST` | `/api/risk-profiles` | `201`, `400`, `409` | Crée un profil de risque |
| `GET` | `/api/risk-profiles/{idAssure}` | `200`, `403`, `404` | Consulte un profil de risque |
| `PUT` | `/api/risk-profiles/{idAssure}` | `200`, `400`, `403`, `404` | Met à jour un profil de risque |
| `DELETE` | `/api/risk-profiles/{idAssure}` | `204`, `403`, `404` | Supprime un profil de risque (`GESTIONNAIRE`) |
| `POST` | `/api/risk-profiles/{idAssure}/score` | `200`, `400`, `403`, `404`, `503` | Évalue le score prédictif via `predictive-scoring` (`basePremium=500.0` par défaut en démo) |
| `GET` | `/api/risk-parameters` | `200`, `401` | Liste les paramètres de risque |
| `POST` | `/api/risk-parameters` | `201`, `400`, `403`, `409` | Crée un paramètre de risque (`ACTUAIRE`) |
| `GET` | `/api/risk-parameters/{id}` | `200`, `400`, `404` | Consulte un paramètre de risque |
| `PUT` | `/api/risk-parameters/{id}` | `200`, `400`, `403`, `404` | Modifie un paramètre de risque (`ACTUAIRE`) |
| `DELETE` | `/api/risk-parameters/{id}` | `204`, `400`, `403`, `404` | Désactive logiquement (`actif=false`) (`ACTUAIRE`) |

## Sécurité Keycloak & Communication Sync / Async

- **Keycloak (OAuth2 Resource Server)** :
  - `ACTUAIRE` gère les paramètres de risque (`/api/risk-parameters`) et analyse/score tous les profils.
  - `ASSURE` accède, modifie et évalue uniquement son propre profil (`idAssure == sub` du jeton).
  - `GESTIONNAIRE` gère tous les profils de risque.
  - `ADMIN` accède à `/actuator/metrics` et `/actuator/refresh` (`/actuator/health` et `/actuator/info` sont publics).
- **OpenFeign + Circuit Breaker (`scoringCB`)** : `POST /api/risk-profiles/{idAssure}/score?basePremium=500.0&chronicDiseases=0` appelle `predictive-scoring` (`POST /api/scoring`) via Eureka en utilisant `ProfilRisque.id` comme `insuredId` stable et le nombre de sinistres approuvés sur les 12 derniers mois (`sinistre_traite`) comme `claimsLastYear`. Retourne `503` (sans fabriquer de score) si `predictive-scoring` est indisponible.
- **RabbitMQ (`acturisk.events` → `risk.sinistre-approuve`)** : consomme `sinistre.approuve` de manière idempotente (table `sinistre_traite`), met à jour `nombreSinistres` et `dernierSinistreDate` (même hors ordre chronologique). Si le profil est absent, 3 tentatives puis routage vers `risk.sinistre-approuve.dlq`.

Chaque réponse sur `/api/**` inclut l’en-tête `X-Served-By: risk-service:<port>` et journalise le port dans la console.

## URLs utiles

| URL | Rôle |
| --- | --- |
| `http://localhost:8761/` | Tableau de bord Eureka (`RISK-SERVICE` avec instances `8084` et `8094`) |
| `http://localhost:8090/swagger-ui.html` | Swagger UI centralisé via la Gateway (sélectionner `risk-service`) |
| `http://localhost:8084/swagger-ui.html` | Swagger UI autonome de `risk-service` |
| `http://localhost:8084/v3/api-docs` | Spécification OpenAPI JSON |
| `http://localhost:8084/actuator/health` | Santé du service (`UP` / `DOWN`) |
| `http://localhost:8084/actuator/info` | Métadonnées du service |
| `http://localhost:8084/actuator/metrics` | Métriques Spring Boot |

## Tests manuels d’intégration (via la Gateway `8090`)

```sh
# 1. Vérifier la découverte et le Load Balancing (observer X-Served-By et les logs 8084 / 8094)
for i in 1 2 3 4; do
  curl -i -s http://localhost:8090/api/risk-profiles/hello | grep -E "HTTP/|X-Served-By|hello"
done

# 2. CRUD Profils de risque
curl -i http://localhost:8090/api/risk-profiles \
  -H 'Content-Type: application/json' \
  -d '{"idAssure":"DEMO-001","dateNaissance":"1990-01-01","tailleCm":175,"poidsKg":72.5,"fumeur":false,"niveauActivite":"MOYEN"}'

curl -fsS http://localhost:8090/api/risk-profiles
curl -fsS http://localhost:8090/api/risk-profiles/DEMO-001

curl -i -X PUT http://localhost:8090/api/risk-profiles/DEMO-001 \
  -H 'Content-Type: application/json' \
  -d '{"dateNaissance":"1990-01-01","tailleCm":175,"poidsKg":74.0,"fumeur":true,"niveauActivite":"ELEVE"}'

curl -i -X DELETE http://localhost:8090/api/risk-profiles/DEMO-001

# 3. CRUD Paramètres de risque
curl -fsS http://localhost:8090/api/risk-parameters
curl -i http://localhost:8090/api/risk-parameters \
  -H 'Content-Type: application/json' \
  -d '{"facteur":"AGE_ELEVE","poids":0.75,"seuil":60.0,"actif":true}'
curl -fsS http://localhost:8090/api/risk-parameters/4
curl -i -X DELETE http://localhost:8090/api/risk-parameters/4

# 4. Circuit Breaker : arrêter les deux instances risk-service puis appeler la Gateway
curl -i http://localhost:8090/api/risk-parameters
```

## Tests automatisés

```sh
mvn test
```

Les tests unitaires utilisent Mockito et les tests d’intégration utilisent MockMvc + H2 en mode PostgreSQL (`src/test/resources/application-test.yml`). Pour exécuter la suite contre une base PostgreSQL dédiée :

```sh
RISK_TEST_DB_URL=jdbc:postgresql://127.0.0.1:5432/risk_test \
RISK_TEST_DB_USER=postgres \
RISK_TEST_DB_PASSWORD=postgres \
mvn test
```

## Configuration et securite
- Configuration : Config Server (8888), fichiers `application.yml` et `risk-service.yml` de `config-repo`.
  Sans Config Server, le service ne demarre pas.
- Securite : jeton Keycloak obligatoire (realm `acturisk`, 8180), sauf sante, informations et Swagger.
  Droits par role : `Documentation/Suivi/04-keycloak.md`.

Les variables `RISK_*` restent valables.
