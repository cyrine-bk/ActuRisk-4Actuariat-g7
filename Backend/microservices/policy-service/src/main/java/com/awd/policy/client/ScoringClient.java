package com.awd.policy.client;

import com.awd.policy.dto.DevisRequest;
import com.awd.policy.dto.DevisResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** Client OpenFeign du service Python : name = son nom dans Eureka. */
@FeignClient(name = "predictive-scoring")
public interface ScoringClient {

    @PostMapping("/api/scoring/devis")
    DevisResponse calculerDevis(@RequestBody DevisRequest request);
}
