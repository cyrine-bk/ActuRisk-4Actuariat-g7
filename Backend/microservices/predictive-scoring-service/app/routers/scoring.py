"""Routes du scoring : /api/scoring/...

ATTENTION : /hello et /slow doivent rester AVANT /{scoring_id}, sinon "hello" serait pris pour un id.
"""
import time
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status

from app import repository
from app.config import PORT
from app.schemas import HelloResponse, RiskLevel, ScoringRequest, ScoringResponse
from app.scoring_engine import compute
from app.security import Appelant, appelant, exige_role

# Toutes les routes exigent un jeton Keycloak valide
router = APIRouter(prefix="/api/scoring", tags=["Scoring"], dependencies=[Depends(appelant)])

ASSURE_OU_ACTUAIRE = Depends(exige_role("ASSURE", "ACTUAIRE"))

NOT_FOUND = {404: {"description": "Scoring introuvable"}}


def _build(request: ScoringRequest) -> dict:
    """Donnees saisies + resultat du calcul."""
    score, level, premium = compute(request.age, request.bmi, request.smoker,
                                    request.chronicDiseases, request.claimsLastYear,
                                    request.basePremium)
    return {**request.model_dump(), "riskScore": score, "riskLevel": level, "adjustedPremium": premium}


def _charger(scoring_id: str, qui: Appelant) -> dict:
    """404 si le scoring n'existe pas, 403 s'il appartient a un autre assure."""
    doc = repository.find_by_id(scoring_id)
    if doc is None:
        raise _not_found(scoring_id)
    if qui.proprietaire_impose and doc.get("ownerId") != qui.proprietaire_impose:
        raise HTTPException(status_code=403, detail="Ce scoring appartient a un autre assure")
    return doc


def _not_found(scoring_id: str) -> HTTPException:
    return HTTPException(status_code=404, detail=f"Scoring introuvable avec l'id {scoring_id}")


@router.get(
    "/hello",
    response_model=HelloResponse,
    summary="Hello du predictive-scoring-service",
    description="Verifie que le microservice est demarre. Affiche le port de l'instance qui repond.",
)
def hello() -> HelloResponse:
    return HelloResponse(message=f"hello I'm predictive-scoring-service (port {PORT})")


@router.get(
    "/slow",
    summary="[TEST] Reponse lente pour declencher le timeout du Circuit Breaker",
    description="ENDPOINT DE TEST (a supprimer apres les captures) : repond apres 7 s, "
                "au-dela du timeout de 5 s de la gateway.",
)
def slow() -> dict:
    time.sleep(7)
    return {"message": f"reponse lente de predictive-scoring-service (port {PORT})"}


@router.post(
    "",
    response_model=ScoringResponse,
    status_code=status.HTTP_201_CREATED,
    summary="Calculer et enregistrer un scoring",
)
def create_scoring(request: ScoringRequest,
                   qui: Appelant = Depends(exige_role("ASSURE", "GESTIONNAIRE", "ACTUAIRE"))) -> dict:
    # GESTIONNAIRE : evaluation demandee depuis risk-service (POST /api/risk-profiles/{idAssure}/score)
    return repository.create(_build(request), qui.id)


@router.get(
    "",
    response_model=list[ScoringResponse],
    summary="Lister les scorings (un assure ne voit que les siens ; filtre optionnel par niveau de risque)",
)
def list_scorings(riskLevel: Optional[RiskLevel] = Query(default=None),
                  qui: Appelant = ASSURE_OU_ACTUAIRE) -> list[dict]:
    return repository.find_all(riskLevel.value if riskLevel else None, qui.proprietaire_impose)


@router.get(
    "/{scoring_id}",
    response_model=ScoringResponse,
    responses=NOT_FOUND,
    summary="Consulter un scoring par son id",
)
def get_scoring(scoring_id: str, qui: Appelant = ASSURE_OU_ACTUAIRE) -> dict:
    return _charger(scoring_id, qui)


@router.put(
    "/{scoring_id}",
    response_model=ScoringResponse,
    responses=NOT_FOUND,
    summary="Modifier un scoring (le score est recalcule)",
)
def update_scoring(scoring_id: str, request: ScoringRequest, qui: Appelant = ASSURE_OU_ACTUAIRE) -> dict:
    _charger(scoring_id, qui)
    doc = repository.update(scoring_id, _build(request))
    if doc is None:
        raise _not_found(scoring_id)
    return doc


@router.delete(
    "/{scoring_id}",
    status_code=status.HTTP_204_NO_CONTENT,
    responses=NOT_FOUND,
    summary="Supprimer un scoring",
)
def delete_scoring(scoring_id: str, qui: Appelant = ASSURE_OU_ACTUAIRE) -> Response:
    _charger(scoring_id, qui)
    if not repository.delete(scoring_id):
        raise _not_found(scoring_id)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
