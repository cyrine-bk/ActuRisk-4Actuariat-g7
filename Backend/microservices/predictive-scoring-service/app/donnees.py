"""Collections MongoDB alimentees par les evenements et les devis."""
from datetime import date, datetime, timedelta, timezone
from typing import Optional

from pymongo.errors import DuplicateKeyError

from app.database import base


def _maintenant() -> datetime:
    return datetime.now(timezone.utc)


# ---- devis
def enregistrer_devis(devis: dict) -> dict:
    doc = {**devis, "dateDevis": _maintenant()}
    base()["devis"].insert_one(doc)
    doc["id"] = str(doc.pop("_id"))
    return doc


# ---- score courant (un par assure)
def enregistrer_score(id_assure: str, score: dict) -> None:
    base()["scores"].update_one({"_id": id_assure}, {"$set": {**score, "dateCalcul": _maintenant()}}, upsert=True)


def score(id_assure: str) -> Optional[dict]:
    doc = base()["scores"].find_one({"_id": id_assure})
    return {"idAssure": doc.pop("_id"), **doc} if doc else None


# ---- historique des sinistres (un par assure)
def ajouter_sinistre(id_assure: str, id_sinistre: int, montant: float, date_incident: str) -> bool:
    """False si ce sinistre est deja compte (message recu deux fois)."""
    try:
        base()["historique_sinistres"].update_one(
            {"_id": id_assure, "sinistres.id": {"$ne": id_sinistre}},
            {"$push": {"sinistres": {"id": id_sinistre, "date": date_incident}},
             "$inc": {"nombreSinistres": 1, "montantTotalRembourse": montant},
             "$max": {"dateDernierSinistre": date_incident}},
            upsert=True)
        return True
    except DuplicateKeyError:  # le document existe et contient deja ce sinistre
        return False


def historique(id_assure: str) -> Optional[dict]:
    doc = base()["historique_sinistres"].find_one({"_id": id_assure}, {"sinistres": 0})
    return {"idAssure": doc.pop("_id"), **doc} if doc else None


def sinistres_12_mois(id_assure: str) -> int:
    doc = base()["historique_sinistres"].find_one({"_id": id_assure}) or {}
    limite = (date.today() - timedelta(days=365)).isoformat()
    return sum(1 for s in doc.get("sinistres", []) if s["date"] >= limite)


# ---- portefeuille de contrats
def enregistrer_contrat(evenement: dict) -> None:
    champs = {c: evenement.get(c) for c in ("numeroContrat", "idAssure", "statut", "primeMensuelle", "dateDebut", "dateFin")}
    base()["portefeuille"].update_one({"_id": evenement["idContrat"]}, {"$set": champs}, upsert=True)


def portefeuille() -> dict:
    actifs = list(base()["portefeuille"].find({"statut": "ACTIF"}))
    niveaux = {n: base()["scores"].count_documents({"niveau": n}) for n in ("LOW", "MEDIUM", "HIGH")}
    return {"contratsActifs": len(actifs),
            "contratsResilies": base()["portefeuille"].count_documents({"statut": "RESILIE"}),
            "primesMensuelles": round(sum(c["primeMensuelle"] for c in actifs), 2),
            "assuresParNiveau": niveaux}
