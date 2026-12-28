"""predictive-scoring-service - point d'entree.

Lancement : python -m app.main                       (port 8085 par defaut)
       ou : uvicorn app.main:app --reload --port 8085

Deuxieme instance (load balancing) - PORT doit correspondre au port d'ecoute :
  PowerShell : $env:PORT=8095; python -m app.main
  cmd        : set PORT=8095 && python -m app.main

Le service s'enregistre dans Eureka sous le nom PREDICTIVE-SCORING au demarrage
et se desinscrit a l'arret (Ctrl+C). EUREKA_ENABLED=false pour le desactiver.
"""
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from pymongo.errors import PyMongoError

from app import consumer
from app.config import PORT
from app.eureka import create_eureka_client, eureka_enabled
from app.routers import devis, health, scoring


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Enregistrement dans Eureka au demarrage, desinscription a l'arret."""
    client = None
    if eureka_enabled():
        client = create_eureka_client(PORT)
        try:
            await client.start()  # enregistrement + heartbeat toutes les 30 s
            print(f"Enregistre dans Eureka sous PREDICTIVE-SCORING (localhost:{PORT})")
        except Exception as e:  # Eureka injoignable : le service demarre quand meme
            print(f"Enregistrement Eureka impossible : {e}")

    consumer.demarrer()

    yield  # ---- l'application tourne ----

    if client is not None:
        try:
            await client.stop()  # desinscription d'Eureka
            print("Desinscrit d'Eureka")
        except Exception:
            pass


app = FastAPI(
    title="predictive-scoring-service API",
    version="1.0.0",
    description="Microservice commun ActuRisk (Python / FastAPI, MongoDB) : score de risque et prime ajustee.",
    # Serveur relatif : "Try it out" appelle l'hote de la page Swagger
    # (gateway :8080 -> via la gateway, ou :8085 -> appel direct)
    servers=[{"url": "/", "description": "Hote de la page Swagger"}],
    docs_url="/swagger-ui",       # Swagger UI
    openapi_url="/v3/api-docs",   # OpenAPI JSON (meme URL que les services Spring)
    redoc_url="/redoc",
    lifespan=lifespan,
)



@app.middleware("http")
async def add_instance_header(request: Request, call_next):
    """En-tete X-Served-By : indique quelle instance a traite la requete (load balancing)."""
    response = await call_next(request)
    response.headers["X-Served-By"] = f"predictive-scoring:{PORT}"
    return response


@app.exception_handler(PyMongoError)
async def mongo_error_handler(request: Request, exc: PyMongoError):
    return JSONResponse(status_code=503, content={"detail": "MongoDB indisponible"})


app.include_router(devis.router)  # avant scoring : /portefeuille serait pris pour un id
app.include_router(scoring.router)
app.include_router(health.router)


if __name__ == "__main__":
    import uvicorn

    uvicorn.run("app.main:app", host="0.0.0.0", port=PORT, reload=True)
