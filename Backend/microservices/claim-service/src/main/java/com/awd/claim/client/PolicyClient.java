package com.awd.claim.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Communication SYNCHRONE avec policy-service (OpenFeign).
 *
 * name = "policy-service" : nom du service dans Eureka. Aucune adresse n'est ecrite ici :
 * Spring Cloud LoadBalancer interroge Eureka et choisit une instance (round-robin).
 * fallbackFactory : reponse de repli si policy-service est arrete ou trop lent (Circuit Breaker).
 *
 * L'appel est interne (service a service) : la securite Keycloak est geree une seule fois, par la gateway.
 */
@FeignClient(name = "policy-service", fallbackFactory = PolicyClientFallbackFactory.class)
public interface PolicyClient {

    @GetMapping("/api/contrats/{id}")
    ContratDto getContrat(@PathVariable("id") Long id);
}
