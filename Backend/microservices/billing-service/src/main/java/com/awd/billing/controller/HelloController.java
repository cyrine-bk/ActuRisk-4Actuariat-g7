package com.awd.billing.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cotisations")
@Tag(name = "billing-service", description = "Microservice de gestion des cotisations, paiements et remboursements")
public class HelloController {

    @GetMapping("/hello")
    @Operation(summary = "Verifier que le microservice est demarre")
    @ApiResponse(responseCode = "200", description = "Microservice disponible")
    public String hello() {
        return "hello I'm billing-service";
    }
}
