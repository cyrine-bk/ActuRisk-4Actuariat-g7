package fr.acturisk.risque.client;

import fr.acturisk.risque.dto.ScoringClientDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Client OpenFeign vers predictive-scoring (résolution dynamique via Eureka).
 */
@FeignClient(name = "predictive-scoring")
public interface PredictiveScoringClient {

    @PostMapping("/api/scoring")
    ScoringClientDto.Reponse calculerScoring(@RequestBody ScoringClientDto.Requete requete);
}
