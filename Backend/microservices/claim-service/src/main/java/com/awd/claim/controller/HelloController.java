package com.awd.claim.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
@Tag(name = "claim-service", description = "Microservice de declaration et d'instruction des sinistres")
public class HelloController {

    // Port reel de l'instance (8083, 8093...) : permet de voir quelle instance repond
    @Value("${server.port:8083}")
    private String port;

    @GetMapping("/hello")
    @Operation(summary = "Verifier que le microservice est demarre")
    @ApiResponse(responseCode = "200", description = "Microservice disponible")
    public String hello() {
        return "hello I'm claim-service (port " + port + ")";
    }

    /**
     * ENDPOINT DE TEST UNIQUEMENT (a supprimer apres les captures).
     * Repond apres 7 s : depasse le timeout de 5 s de la gateway -> declenche le fallback.
     */
    @GetMapping("/slow")
    @Operation(summary = "[TEST] Reponse lente pour declencher le timeout du Circuit Breaker")
    public String slow() throws InterruptedException {
        Thread.sleep(7000);
        return "reponse lente de claim-service (port " + port + ")";
    }
}
