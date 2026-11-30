package fr.acturisk.risque.dto;

import fr.acturisk.risque.modele.ParametreRisque;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

@Schema(description = "Paramètre de calcul du risque")
public record ParametreRisqueDto(
        @Schema(description = "Identifiant technique du paramètre", example = "1")
        Long id,
        @Schema(description = "Code métier du facteur de risque", example = "TABAGISME")
        String facteur,
        @Schema(description = "Coefficient appliqué au facteur", example = "1.0")
        double poids,
        @Schema(description = "Seuil de déclenchement du facteur", example = "1.0")
        double seuil,
        @Schema(description = "Indique si le paramètre est actif", example = "true")
        boolean actif) {
    public static ParametreRisqueDto depuis(ParametreRisque parametre) {
        return new ParametreRisqueDto(parametre.getId(), parametre.getFacteur(), parametre.getPoids(),
                parametre.getSeuil(), parametre.isActif());
    }

    @Schema(description = "Données requises pour créer un paramètre de risque")
    public record Creation(
            @Schema(description = "Code métier unique du facteur de risque", example = "AGE_ELEVE")
            @NotBlank @Size(max = 255) String facteur,
            @Schema(description = "Coefficient appliqué au facteur (positif ou nul)", example = "0.75")
            @NotNull @PositiveOrZero @DecimalMax("1.7976931348623157E308") Double poids,
            @Schema(description = "Seuil de déclenchement du facteur (positif ou nul)", example = "60.0")
            @NotNull @PositiveOrZero @DecimalMax("1.7976931348623157E308") Double seuil,
            @Schema(description = "Indique si le paramètre est actif", example = "true")
            @NotNull Boolean actif) {}

    @Schema(description = "Données modifiables d’un paramètre de risque")
    public record Modification(
            @Schema(description = "Coefficient appliqué au facteur (positif ou nul)", example = "1.25")
            @NotNull @PositiveOrZero @DecimalMax("1.7976931348623157E308") Double poids,
            @Schema(description = "Seuil de déclenchement du facteur (positif ou nul)", example = "1.0")
            @NotNull @PositiveOrZero @DecimalMax("1.7976931348623157E308") Double seuil,
            @Schema(description = "Indique si le paramètre est actif", example = "true")
            @NotNull Boolean actif) {}
}
