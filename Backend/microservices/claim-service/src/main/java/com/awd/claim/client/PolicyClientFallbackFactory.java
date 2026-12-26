package com.awd.claim.client;

import com.awd.claim.exception.ServiceUnavailableException;
import feign.FeignException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Repli du Circuit Breaker pour PolicyClient.
 * - Erreur metier de policy-service (4xx, ex : 404 contrat introuvable) : on la relance telle quelle.
 * - Service arrete, injoignable, timeout, circuit ouvert : ServiceUnavailableException (HTTP 503).
 */
@Component
public class PolicyClientFallbackFactory implements FallbackFactory<PolicyClient> {

    @Override
    public PolicyClient create(Throwable cause) {
        return new PolicyClient() {
            @Override
            public ContratDto getContrat(Long id) {
                if (cause instanceof FeignException fe && fe.status() >= 400 && fe.status() < 500) {
                    throw fe;
                }
                throw new ServiceUnavailableException(
                        "policy-service est indisponible (" + cause.getClass().getSimpleName() + ")");
            }
        };
    }
}
