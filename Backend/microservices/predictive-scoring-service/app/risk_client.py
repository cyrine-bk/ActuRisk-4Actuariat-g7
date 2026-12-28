"""Appel synchrone vers risk-service (httpx), trouve par son nom dans Eureka."""
import random
import threading
import time
from urllib.parse import quote

import httpx

from app.config import EUREKA_SERVER, KEYCLOAK_TOKEN_URI, SCORING_CLIENT_ID, SCORING_CLIENT_SECRET

DELAI = 1.5  # secondes, par appel : la gateway abandonne apres 5 s


class ProfilAbsent(Exception):
    """L'assure n'a pas encore de profil de risque."""


class ServiceIndisponible(Exception):
    """Eureka, Keycloak ou risk-service ne repond pas correctement."""


_verrou = threading.Lock()
_jeton = {"valeur": "", "expire": 0.0}


def _jeton_service() -> str:
    """Jeton du service lui-meme (grant_type=client_credentials), garde jusqu'a 30 s avant son expiration."""
    with _verrou:
        if time.time() > _jeton["expire"] - 30:
            r = httpx.post(KEYCLOAK_TOKEN_URI, timeout=DELAI, data={
                "grant_type": "client_credentials",
                "client_id": SCORING_CLIENT_ID, "client_secret": SCORING_CLIENT_SECRET})
            r.raise_for_status()
            _jeton.update(valeur=r.json()["access_token"], expire=time.time() + r.json()["expires_in"])
        return _jeton["valeur"]


def _adresse_risk() -> str:
    r = httpx.get(f"{EUREKA_SERVER.rstrip('/')}/apps/RISK-SERVICE", headers={"Accept": "application/json"}, timeout=DELAI)
    r.raise_for_status()
    instances = r.json()["application"]["instance"]
    if isinstance(instances, dict):
        instances = [instances]
    actives = [i for i in instances if i["status"] == "UP"]
    if not actives:
        raise ServiceIndisponible("Aucune instance de risk-service")
    i = random.choice(actives)
    return f"http://{i['ipAddr']}:{i['port']['$']}"


def profil_risque(id_assure: str) -> dict:
    """GET /api/risk-profiles/{idAssure}"""
    try:
        r = httpx.get(f"{_adresse_risk()}/api/risk-profiles/{quote(id_assure, safe='')}",
                      headers={"Authorization": f"Bearer {_jeton_service()}"}, timeout=DELAI)
        if r.status_code == 404:
            raise ProfilAbsent(id_assure)
        r.raise_for_status()
        return r.json()
    except (httpx.HTTPError, KeyError, ValueError) as e:
        raise ServiceIndisponible(f"risk-service : {e}") from e
