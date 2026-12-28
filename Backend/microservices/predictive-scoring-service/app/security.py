"""Verification des jetons Keycloak : 401 sans jeton valide, 403 sans le bon role."""
from dataclasses import dataclass
from typing import Optional

import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from app.config import JWT_ISSUER, JWT_JWKS

_bearer = HTTPBearer(auto_error=False, description="Jeton Keycloak (access_token)")
_cles = jwt.PyJWKClient(JWT_JWKS, cache_keys=True, timeout=5)  # cles publiques du realm, gardees en cache


@dataclass(frozen=True)
class Appelant:
    id: str  # identifiant Keycloak (sub)
    roles: frozenset[str]

    @property
    def proprietaire_impose(self) -> Optional[str]:
        """None pour un actuaire (voit tout) ; sinon le seul proprietaire dont il voit les scorings."""
        return None if "ACTUAIRE" in self.roles else self.id


def appelant(jeton: Optional[HTTPAuthorizationCredentials] = Depends(_bearer)) -> Appelant:
    if jeton is None:
        raise _non_authentifie("Jeton absent")
    try:
        cle = _cles.get_signing_key_from_jwt(jeton.credentials).key
        # Signature, emetteur et expiration ; pas d'audience, comme les services Spring
        claims = jwt.decode(jeton.credentials, cle, algorithms=["RS256"], issuer=JWT_ISSUER,
                            options={"require": ["exp", "iss", "sub"], "verify_aud": False})
    except jwt.PyJWKClientConnectionError as e:
        raise HTTPException(status_code=503, detail="Keycloak indisponible") from e
    except jwt.PyJWTError as e:
        raise _non_authentifie("Jeton invalide ou expire") from e
    acces = claims.get("realm_access") or {}
    return Appelant(id=claims["sub"], roles=frozenset(acces.get("roles") or []))


def exige_role(*roles: str):
    """Dependance FastAPI : l'appelant doit avoir au moins un des roles."""
    def verifier(qui: Appelant = Depends(appelant)) -> Appelant:
        if qui.roles.isdisjoint(roles):
            raise HTTPException(status_code=403, detail="Role insuffisant")
        return qui
    return verifier


def _non_authentifie(detail: str) -> HTTPException:
    return HTTPException(status_code=401, detail=detail, headers={"WWW-Authenticate": "Bearer"})
