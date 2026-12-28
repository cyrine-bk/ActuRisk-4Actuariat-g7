package fr.acturisk.risque.service;

import feign.FeignException;
import feign.codec.DecodeException;
import fr.acturisk.risque.client.PredictiveScoringClient;
import fr.acturisk.risque.dto.ScoreRisqueDto;
import fr.acturisk.risque.dto.ScoringClientDto;
import fr.acturisk.risque.repository.ProfilRisqueRepository;
import fr.acturisk.risque.repository.SinistreTraiteRepository;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;

@Service
public class ScoringRisqueService {

    private final ProfilRisqueRepository profils;
    private final SinistreTraiteRepository sinistresTraites;
    private final PredictiveScoringClient scoringClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public ScoringRisqueService(ProfilRisqueRepository profils,
                                SinistreTraiteRepository sinistresTraites,
                                PredictiveScoringClient scoringClient,
                                CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.profils = profils;
        this.sinistresTraites = sinistresTraites;
        this.scoringClient = scoringClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    @Transactional(readOnly = true)
    public ScoreRisqueDto evaluer(String idAssure, double basePremium, int chronicDiseases) {
        var profil = profils.findByIdAssure(idAssure).orElseThrow(() ->
                new RessourceIntrouvableException("Profil de risque introuvable pour l’assuré " + idAssure + "."));
        if (profil.getId() == null || profil.getId() <= 0) {
            throw new DonneesScoringInvalidesException("Identifiant technique du profil indisponible pour le scoring.");
        }

        LocalDate aujourdhui = LocalDate.now(ZoneOffset.UTC);
        int age = Period.between(profil.getDateNaissance(), aujourdhui).getYears();
        double tailleM = profil.getTailleCm() / 100.0;
        double bmi = Math.round((profil.getPoidsKg() / (tailleM * tailleM)) * 100.0) / 100.0;
        if (age < 0 || age > 120 || bmi <= 10.0 || bmi > 70.0) {
            throw new DonneesScoringInvalidesException(
                    "Âge (" + age + ") ou IMC (" + bmi + ") hors des bornes acceptées par predictive-scoring.");
        }

        int claimsLastYear = sinistresTraites.countByIdAssureAndDateIncidentGreaterThanEqual(
                idAssure, aujourdhui.minusYears(1));

        var requete = new ScoringClientDto.Requete(
                profil.getId(), age, bmi, profil.isFumeur(), chronicDiseases, claimsLastYear, basePremium);

        var cb = circuitBreakerFactory.create("scoringCB");
        ScoringClientDto.Reponse reponse = cb.run(
                () -> scoringClient.calculerScoring(requete),
                throwable -> {
                    if (throwable instanceof DecodeException decodeEx) {
                        throw new ServiceScoringReponseInvalideException(
                                "Réponse illisible de predictive-scoring.", decodeEx);
                    }
                    if (throwable instanceof FeignException fe && (fe.status() == 400 || fe.status() == 422)) {
                        throw new DonneesScoringInvalidesException(
                                "Paramètres rejetés par predictive-scoring.");
                    }
                    throw new ServiceScoringIndisponibleException(
                            "Le service predictive-scoring est temporairement indisponible.", throwable);
                });

        return ScoreRisqueDto.depuis(idAssure, reponse);
    }
}
