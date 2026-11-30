package fr.acturisk.risque.modele;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Niveau d’activité physique de l’assuré")
public enum NiveauActivite {
    FAIBLE, MOYEN, ELEVE
}
