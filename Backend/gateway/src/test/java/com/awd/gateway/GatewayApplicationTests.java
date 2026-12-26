package com.awd.gateway;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@TestPropertySource(locations = "file:src/main/resources/application.properties", properties = "eureka.client.enabled=false")
class GatewayApplicationTests {

    @Autowired
    private WebTestClient webClient;

    @Test
    void contextLoads() {
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/contrats", "/api/claims", "/api/cotisations", "/api/risk-profiles", "/api/scoring"})
    void refuseLesAppelsSansJeton(String chemin) {
        webClient.get().uri(chemin).exchange().expectStatus().isUnauthorized();
    }

    @Test
    void portailSwaggerAccessibleSansJeton() {
        webClient.get().uri("/v3/api-docs/swagger-config").exchange().expectStatus().isOk();
    }

    @Test
    void exposeCircuitBreakerMonitoringEndpoints() {
        webClient.get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");

        webClient.get().uri("/actuator/circuitbreakers")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.circuitBreakers").exists();

        webClient.get().uri("/actuator/circuitbreakerevents")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.circuitBreakerEvents").exists();
    }
}
