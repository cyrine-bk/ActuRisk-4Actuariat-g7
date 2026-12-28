"""Devis, score courant, historique et portefeuille."""
from datetime import datetime
from typing import Callable, Optional

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field

from app import donnees
from app.evaluation import evaluer
from app.risk_client import ProfilAbsent, ServiceIndisponible
from app.schemas import RiskLevel
from app.security import Appelant, exige_role

router = APIRouter(prefix="/api/scoring", tags=["Devis et suivi"])

ASSURE_OU_ACTUAIRE = Depends(exige_role("ASSURE", "ACTUAIRE"))


class DevisRequest(BaseModel):
    idAssure: Optional[str] = Field(None, description="Ignore pour un assure : lu dans le jeton")
    idFormule: int = Field(..., gt=0, examples=[1])
    primeDeBase: float = Field(..., gt=0, examples=[45.0])


class DevisResponse(BaseModel):
    id: str
    idAssure: str
    idFormule: int
    primeDeBase: float
    primeAjustee: float
    scoreUtilise: float = Field(..., ge=0, le=1)
    niveau: RiskLevel
    dateDevis: datetime


@router.post("/devis", response_model=DevisResponse, status_code=status.HTTP_201_CREATED,
             summary="Calculer la prime ajustee (appele par policy-service)",
             responses={422: {"description": "Profil de risque manquant"}, 503: {"description": "risk-service indisponible"}})
def calculer_devis(request: DevisRequest,
                   qui: Appelant = Depends(exige_role("ASSURE", "GESTIONNAIRE", "ACTUAIRE"))) -> dict:
    # Un gestionnaire ou un actuaire precise l'assure ; un assure ne peut demander que pour lui-meme
    libre = not qui.roles.isdisjoint({"GESTIONNAIRE", "ACTUAIRE"})
    id_assure = request.idAssure if libre else qui.id
    if not id_assure:
        raise HTTPException(status_code=400, detail="idAssure est obligatoire")
    try:
        r = evaluer(id_assure, request.primeDeBase)
    except ProfilAbsent as e:
        raise HTTPException(status_code=422, detail="Profil de risque manquant") from e
    except ServiceIndisponible as e:
        raise HTTPException(status_code=503, detail="risk-service est indisponible") from e
    return donnees.enregistrer_devis({
        "idAssure": id_assure, "idFormule": request.idFormule, "primeDeBase": request.primeDeBase,
        "primeAjustee": r["primeAjustee"], "scoreUtilise": r["score"], "niveau": r["niveau"]})


@router.get("/portefeuille", summary="Statistiques du portefeuille (actuaire)")
def lire_portefeuille(_: Appelant = Depends(exige_role("ACTUAIRE"))) -> dict:
    return donnees.portefeuille()


@router.get("/scores/{id_assure}", summary="Score courant d'un assure (recalcule par les evenements)")
def lire_score(id_assure: str, qui: Appelant = ASSURE_OU_ACTUAIRE) -> dict:
    return _trouver(donnees.score, id_assure, qui)


@router.get("/historique/{id_assure}", summary="Historique des sinistres d'un assure")
def lire_historique(id_assure: str, qui: Appelant = ASSURE_OU_ACTUAIRE) -> dict:
    return _trouver(donnees.historique, id_assure, qui)


def _trouver(lire: Callable[[str], Optional[dict]], id_assure: str, qui: Appelant) -> dict:
    if qui.proprietaire_impose and qui.proprietaire_impose != id_assure:
        raise HTTPException(status_code=403, detail="Donnees d'un autre assure")
    doc = lire(id_assure)
    if doc is None:
        raise HTTPException(status_code=404, detail="Aucune donnee pour cet assure")
    return doc
