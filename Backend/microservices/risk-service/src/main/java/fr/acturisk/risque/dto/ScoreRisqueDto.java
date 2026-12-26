package fr.acturisk.risque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Résultat de l’évaluation prédictive du profil de risque")
public record ScoreRisqueDto(
        @Schema(description = "Identifiant de l’assuré (Keycloak sub ou identifiant métier)", example = "ASSURE-001")
        String idAssure,
        @Schema(description = "Identifiant technique stable du profil envoyé à predictive-scoring", example = "1")
        long insuredId,
        int age,
        double bmi,
        boolean smoker,
        int chronicDiseases,
        @Schema(description = "Nombre de sinistres approuvés sur les 12 derniers mois", example = "1")
        int claimsLastYear,
        @Schema(description = "Prime de base annuelle utilisée (500.0 par défaut en démonstration)", example = "500.0")
        double basePremium,
        int riskScore,
        String riskLevel,
        double adjustedPremium,
        String scoringId,
        Instant createdAt) {

    public static ScoreRisqueDto depuis(String idAssure, ScoringClientDto.Reponse reponse) {
        return new ScoreRisqueDto(
                idAssure,
                reponse.insuredId(),
                reponse.age(),
                reponse.bmi(),
                reponse.smoker(),
                reponse.chronicDiseases(),
                reponse.claimsLastYear(),
                reponse.basePremium(),
                reponse.riskScore(),
                reponse.riskLevel(),
                reponse.adjustedPremium(),
                reponse.id(),
                reponse.createdAt());
    }
}
