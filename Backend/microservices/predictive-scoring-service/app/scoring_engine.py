"""Calcul du score de risque (0-100) et de la prime ajustee.

Modele volontairement simple et lisible (regles additives) :
  base 10
  + age      : >= 60 ans +25 | 45-59 ans +15 | 30-44 ans +5
  + IMC      : >= 30 +15 | 25-29.9 +7 | < 18.5 +5
  + fumeur   : +20
  + activite physique faible : +5
  + maladies chroniques : +10 par maladie (max +30)
  + sinistres de l'annee : +5 par sinistre (max +15)
Le score est plafonne a 100.
Niveau : < 30 LOW | < 60 MEDIUM | sinon HIGH
Prime ajustee = prime de base x (1 + score / 100)
"""


def compute(age: int, bmi: float, smoker: bool, chronic_diseases: int,
            claims_last_year: int, base_premium: float, low_activity: bool = False) -> tuple[int, str, float]:
    score = 10

    if age >= 60:
        score += 25
    elif age >= 45:
        score += 15
    elif age >= 30:
        score += 5

    if bmi >= 30:
        score += 15
    elif bmi >= 25:
        score += 7
    elif bmi < 18.5:
        score += 5

    if smoker:
        score += 20

    if low_activity:
        score += 5

    score += min(chronic_diseases * 10, 30)
    score += min(claims_last_year * 5, 15)

    score = min(score, 100)

    if score < 30:
        level = "LOW"
    elif score < 60:
        level = "MEDIUM"
    else:
        level = "HIGH"

    adjusted_premium = round(base_premium * (1 + score / 100), 2)
    return score, level, adjusted_premium
