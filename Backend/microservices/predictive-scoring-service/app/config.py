"""Configuration lue au demarrage sur le Config Server, comme les services Spring.

Priorite : variable d'environnement > Config Server.
CONFIG_SERVER_ENABLED=false : pas de Config Server (tests), valeurs par defaut ci-dessous.
"""
import os
import time

import httpx

APP_NAME = "predictive-scoring"  # fichier config-repo/predictive-scoring.properties
CONFIG_SERVER_URL = os.getenv("CONFIG_SERVER_URL", "http://localhost:8888")
PROFILE = os.getenv("SPRING_PROFILES_ACTIVE", "default")


def charger(essais: int = 15, attente: float = 1.5) -> dict:
    """GET /{application}/{profil} : la premiere source de la liste est la plus prioritaire."""
    if os.getenv("CONFIG_SERVER_ENABLED", "true").lower() == "false":
        return {}
    url = f"{CONFIG_SERVER_URL}/{APP_NAME}/{PROFILE}"
    for essai in range(1, essais + 1):
        try:
            reponse = httpx.get(url, timeout=3)
            reponse.raise_for_status()
            proprietes: dict = {}
            for source in reversed(reponse.json()["propertySources"]):
                proprietes.update(source["source"])
            print(f"Configuration lue sur {url}")
            return proprietes
        except (httpx.HTTPError, ValueError, KeyError) as e:
            print(f"Config Server injoignable ({essai}/{essais}) : {url}")
            if essai == essais:
                raise RuntimeError(f"Config Server injoignable : {url}. Demarrez config-server avant ce service.") from e
            time.sleep(attente)
    return {}


_config = charger()


def _valeur(variable: str, cle: str, defaut: str) -> str:
    return str(os.getenv(variable) or _config.get(cle) or defaut)


PORT = int(_valeur("PORT", "server.port", "8085"))
MONGO_URI = _valeur("MONGO_URI", "mongo.uri", "mongodb://localhost:27017")
MONGO_DB = _valeur("MONGO_DB", "mongo.db", "scoring_db")
EUREKA_SERVER = _valeur("EUREKA_SERVER", "eureka.client.service-url.defaultZone", "http://localhost:8761/eureka")

# Keycloak : realm qui emet les jetons acceptes, et adresse de ses cles publiques
JWT_ISSUER = _valeur("JWT_ISSUER_URI", "spring.security.oauth2.resourceserver.jwt.issuer-uri",
                     "http://localhost:8180/realms/acturisk")
JWT_JWKS = _valeur("JWT_JWK_SET_URI", "spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                   f"{JWT_ISSUER}/protocol/openid-connect/certs")

# Compte de service (Client Credentials) : lire un profil de risque sans utilisateur connecte
KEYCLOAK_TOKEN_URI = _valeur("KEYCLOAK_TOKEN_URI", "keycloak.token-uri",
                             f"{JWT_ISSUER}/protocol/openid-connect/token")
SCORING_CLIENT_ID = "predictive-scoring-service"
SCORING_CLIENT_SECRET = os.getenv("SCORING_CLIENT_SECRET", "acturisk-scoring-dev-secret")

# RabbitMQ : identifiants hors du depot de configuration
RABBITMQ_ENABLED = os.getenv("RABBITMQ_ENABLED", "true").lower() != "false"
RABBITMQ_HOST = _valeur("RABBITMQ_HOST", "spring.rabbitmq.host", "localhost")
RABBITMQ_PORT = int(_valeur("RABBITMQ_PORT", "spring.rabbitmq.port", "5672"))
RABBITMQ_USER = os.getenv("RABBITMQ_USER", "guest")
RABBITMQ_PASSWORD = os.getenv("RABBITMQ_PASSWORD", "guest")
