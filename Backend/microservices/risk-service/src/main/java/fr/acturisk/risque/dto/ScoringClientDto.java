package fr.acturisk.risque.dto;

import java.time.Instant;

/** Contrats JSON d’échange avec predictive-scoring-service. */
public final class ScoringClientDto {

    private ScoringClientDto() {}

    public record Requete(
            long insuredId,
            int age,
            double bmi,
            boolean smoker,
            int chronicDiseases,
            int claimsLastYear,
            double basePremium) {}

    public record Reponse(
            String id,
            long insuredId,
            int age,
            double bmi,
            boolean smoker,
            int chronicDiseases,
            int claimsLastYear,
            double basePremium,
            int riskScore,
            String riskLevel,
            double adjustedPremium,
            Instant createdAt,
            Instant updatedAt) {}
}
