"""Score d'un assure : profil de risque (risk-service) + historique des sinistres (MongoDB)."""
from datetime import date

from app import donnees
from app.risk_client import profil_risque
from app.scoring_engine import compute

VERSION_MODELE = "regles-1.1"


def evaluer(id_assure: str, prime_de_base: float = 1.0) -> dict:
    profil = profil_risque(id_assure)
    naissance, jour = date.fromisoformat(profil["dateNaissance"]), date.today()
    age = jour.year - naissance.year - ((jour.month, jour.day) < (naissance.month, naissance.day))
    imc = round(profil["poidsKg"] / (profil["tailleCm"] / 100) ** 2, 1)
    sinistres = donnees.sinistres_12_mois(id_assure)
    activite_faible = profil["niveauActivite"] == "FAIBLE"
    # Maladies chroniques : absentes du profil de risque, donc 0
    score, niveau, prime = compute(age, imc, profil["fumeur"], 0, sinistres, prime_de_base, activite_faible)
    return {
        "score": score / 100, "niveau": niveau, "primeAjustee": prime, "versionModele": VERSION_MODELE,
        "facteurs": [{"nom": "AGE", "valeur": age}, {"nom": "IMC", "valeur": imc},
                     {"nom": "TABAC", "valeur": int(profil["fumeur"])},
                     {"nom": "ACTIVITE_FAIBLE", "valeur": int(activite_faible)},
                     {"nom": "SINISTRES_12_MOIS", "valeur": sinistres}]}


def recalculer(id_assure: str) -> dict:
    """Recalcule et enregistre le score courant de l'assure."""
    resultat = evaluer(id_assure)
    resultat.pop("primeAjustee")
    donnees.enregistrer_score(id_assure, resultat)
    return resultat
