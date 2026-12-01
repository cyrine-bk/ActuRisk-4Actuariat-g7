"""Sante et informations du service, declarees dans Eureka (health_check_url, status_page_url)."""
from fastapi import APIRouter

from app.schemas import HealthResponse, InfoResponse

router = APIRouter(tags=["Observabilite"])


@router.get("/health", response_model=HealthResponse, summary="Etat de sante du service")
def health() -> HealthResponse:
    return HealthResponse(status="UP")


@router.get("/info", response_model=InfoResponse, summary="Informations du service")
def info() -> InfoResponse:
    return InfoResponse(
        name="predictive-scoring-service",
        version="1.0.0",
        description="Microservice commun de calcul du score de risque et de la prime ajustee",
        team="4Actuariat - Groupe 7",
    )
