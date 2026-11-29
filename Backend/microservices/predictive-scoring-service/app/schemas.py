"""Schemas Pydantic : validation des donnees et documentation Swagger."""
from datetime import datetime
from enum import Enum

from pydantic import BaseModel, ConfigDict, Field


class HelloResponse(BaseModel):
    message: str = Field(..., examples=["hello I'm predictive-scoring-service (port 8085)"])


class HealthResponse(BaseModel):
    status: str = Field(..., examples=["UP"])


class InfoResponse(BaseModel):
    name: str
    version: str
    description: str
    team: str


class RiskLevel(str, Enum):
    LOW = "LOW"
    MEDIUM = "MEDIUM"
    HIGH = "HIGH"


class ScoringRequest(BaseModel):
    """Donnees d'entree : le score, le niveau et la prime ajustee sont calcules par le service."""
    model_config = ConfigDict(json_schema_extra={"example": {
        "insuredId": 1, "age": 52, "bmi": 27.5, "smoker": True,
        "chronicDiseases": 1, "claimsLastYear": 2, "basePremium": 1200.00}})

    insuredId: int = Field(..., gt=0, description="Identifiant de l'assure")
    age: int = Field(..., ge=0, le=120)
    bmi: float = Field(..., gt=10, le=70, description="Indice de masse corporelle")
    smoker: bool
    chronicDiseases: int = Field(..., ge=0, le=10, description="Nombre de maladies chroniques")
    claimsLastYear: int = Field(..., ge=0, le=50, description="Sinistres declares sur l'annee ecoulee")
    basePremium: float = Field(..., gt=0, description="Prime de base annuelle")


class ScoringResponse(ScoringRequest):
    id: str
    riskScore: int = Field(..., ge=0, le=100)
    riskLevel: RiskLevel
    adjustedPremium: float
    createdAt: datetime
    updatedAt: datetime
