package com.awd.policy.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contrats")
@Tag(name = "policy-service", description = "Microservice de gestion des formules, garanties et contrats")
public class HelloController {

    @Value("${server.port}")
    private String port;

    @GetMapping("/hello")
    @Operation(summary = "Verifier que le microservice est demarre")
    @ApiResponse(responseCode = "200", description = "Microservice disponible")
    public String hello() {
        return "hello I'm policy-service (port " + port + ")";
    }
}