package fr.acturisk.risque.dto;

import fr.acturisk.risque.modele.NiveauActivite;
import fr.acturisk.risque.modele.ProfilRisque;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Profil de risque d’un assuré")
public record ProfilRisqueDto(
        @Schema(description = "Identifiant technique du profil", example = "1")
        Long id,
        @Schema(description = "Identifiant unique de l’assuré", example = "ASSURE-001")
        String idAssure,
        @Schema(description = "Date de naissance de l’assuré", example = "1990-01-15")
        LocalDate dateNaissance,
        @Schema(description = "Taille de l’assuré en centimètres", example = "175")
        int tailleCm,
        @Schema(description = "Poids de l’assuré en kilogrammes", example = "72.5")
        double poidsKg,
        @Schema(description = "Indique si l’assuré est fumeur", example = "false")
        boolean fumeur,
        @Schema(description = "Niveau d’activité physique de l’assuré", example = "MOYEN")
        NiveauActivite niveauActivite,
        @Schema(description = "Nombre cumulé de sinistres approuvés reçus", example = "0")
        int nombreSinistres,
        @Schema(description = "Date du sinistre approuvé le plus récent", example = "2026-12-10")
        LocalDate dernierSinistreDate,
        @Schema(description = "Date et heure de dernière mise à jour en UTC", example = "2026-11-28T20:30:00")
        LocalDateTime dateMiseAJour) {
    public static ProfilRisqueDto depuis(ProfilRisque profil) {
        return new ProfilRisqueDto(profil.getId(), profil.getIdAssure(), profil.getDateNaissance(),
                profil.getTailleCm(), profil.getPoidsKg(), profil.isFumeur(), profil.getNiveauActivite(),
                profil.getNombreSinistres(), profil.getDernierSinistreDate(), profil.getDateMiseAJour());
    }

    @Schema(description = "Données requises pour créer un profil de risque")
    public record Creation(
            @Schema(description = "Facultatif pour un assuré : son identifiant est lu dans le jeton (sans espace ni '/')", example = "ASSURE-001")
            @Size(max = 255) @Pattern(regexp = "[^/\\s]+") String idAssure,
            @Schema(description = "Date de naissance de l’assuré (dans le passé)", example = "1990-01-15")
            @NotNull @Past LocalDate dateNaissance,
            @Schema(description = "Taille de l’assuré en centimètres (entier positif)", example = "175")
            @NotNull @Positive Integer tailleCm,
            @Schema(description = "Poids de l’assuré en kilogrammes (positif)", example = "72.5")
            @NotNull @Positive @DecimalMax("1.7976931348623157E308") Double poidsKg,
            @Schema(description = "Indique si l’assuré est fumeur", example = "false")
            @NotNull Boolean fumeur,
            @Schema(description = "Niveau d’activité physique de l’assuré", example = "MOYEN")
            @NotNull NiveauActivite niveauActivite) {
        public Creation avecIdAssure(String id) {
            return new Creation(id, dateNaissance, tailleCm, poidsKg, fumeur, niveauActivite);
        }

        public Modification modification() {
            return new Modification(dateNaissance, tailleCm, poidsKg, fumeur, niveauActivite);
        }
    }

    @Schema(description = "Données modifiables d’un profil de risque")
    public record Modification(
            @Schema(description = "Date de naissance de l’assuré (dans le passé)", example = "1990-01-15")
            @NotNull @Past LocalDate dateNaissance,
            @Schema(description = "Taille de l’assuré en centimètres (entier positif)", example = "175")
            @NotNull @Positive Integer tailleCm,
            @Schema(description = "Poids de l’assuré en kilogrammes (positif)", example = "74.0")
            @NotNull @Positive @DecimalMax("1.7976931348623157E308") Double poidsKg,
            @Schema(description = "Indique si l’assuré est fumeur", example = "true")
            @NotNull Boolean fumeur,
            @Schema(description = "Niveau d’activité physique de l’assuré", example = "ELEVE")
            @NotNull NiveauActivite niveauActivite) {}
}
