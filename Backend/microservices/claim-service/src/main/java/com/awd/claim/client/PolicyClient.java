package com.awd.claim.client;

import com.awd.claim.dto.ContratDto;
import com.awd.claim.dto.FormuleDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign de policy-service.
 * name = nom du service dans Eureka : aucune adresse ni port ecrits en dur.
 */
@FeignClient(name = "policy-service")
public interface PolicyClient {

    @GetMapping("/api/contrats/{id}")
    ContratDto findContratById(@PathVariable("id") Long id);

    @GetMapping("/api/formules/{id}")
    FormuleDto findFormuleById(@PathVariable("id") Long id);
}
