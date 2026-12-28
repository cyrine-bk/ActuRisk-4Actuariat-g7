# predictive-scoring-service (MS5 - microservice commun)

Calcul du score de risque des assures et de la prime ajustee (Python / FastAPI, MongoDB).

- Port : 8085 (variable d'environnement `PORT`)
- Nom dans Eureka : PREDICTIVE-SCORING (py-eureka-client, evenement lifespan)

| URL | Role |
| --- | --- |
| http://localhost:8085/api/scoring/hello | Test direct |
| http://localhost:8090/api/scoring/hello | Test via la gateway |
| http://localhost:8085/swagger-ui | Swagger |
| http://localhost:8085/api/scoring | CRUD des scorings (POST, GET, PUT, DELETE) |
| http://localhost:8085/api/scoring/slow | [TEST] reponse en 7 s (timeout Circuit Breaker) |
| http://localhost:8085/health | Sante (declaree dans Eureka) |
| http://localhost:8085/info | Informations (lien de l'instance dans Eureka) |
| http://localhost:8761/eureka/apps/PREDICTIVE-SCORING | Enregistrement dans Eureka |

## Prerequis
MongoDB sur `localhost:27017` (base `scoring_db`, creee automatiquement). Variables : `MONGO_URI`, `MONGO_DB`.
Exemple Docker : `docker run -d -p 27017:27017 --name mongo mongo:7`

## Lancement (Windows)

```
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8085
```

Deuxieme instance : `set PORT=8095 && python -m app.main`

## Configuration et securite
- Configuration : Config Server (8888), fichiers `application.properties` et `predictive-scoring.properties` de `Backend/config-repo`.
  Sans Config Server, le service ne demarre pas.
- Securite : jeton Keycloak obligatoire (realm `acturisk`, 8180), sauf sante, informations et Swagger.
  Droits par role : `Documentation/Suivi/04-keycloak.md`.

Relancer `pip install -r requirements.txt` (PyJWT ajoute). Tests : `python -m unittest`.
