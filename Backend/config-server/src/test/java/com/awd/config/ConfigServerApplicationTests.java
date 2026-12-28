package com.awd.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.junit.jupiter.api.Assertions.*;

/** Verifie les vrais fichiers de Backend/config-repo. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "eureka.client.enabled=false")
class ConfigServerApplicationTests {

    @Autowired
    private TestRestTemplate rest;

    @ParameterizedTest
    @CsvSource({
            "policy-service, default, localhost:5432/policy_db, http://localhost:8761",
            "claim-service,  default, localhost:5432/claim_db,  http://localhost:8761",
            "policy-service, docker,  postgres:5432/policy_db,  http://eureka-server:8761",
            "claim-service,  docker,  postgres:5432/claim_db,   http://eureka-server:8761"})
    void configurationParServiceEtProfil(String service, String profil, String base, String eureka) {
        // Format .properties : valeurs fusionnees, le fichier le plus precis gagne
        String config = rest.getForObject("/" + service + "-" + profil + ".properties", String.class);
        assertTrue(config.contains("spring.datasource.url: jdbc:postgresql://" + base), config);
        assertTrue(config.contains("eureka.client.service-url.defaultZone: " + eureka), config);
    }

    @ParameterizedTest
    @CsvSource({
            "billing-service,    server.port: 8081, jdbc:mysql://localhost:3306/billing_db",
            "risk-service,       server.port: 8084, /risk_db",
            "predictive-scoring, server.port: 8085, mongodb://localhost:27017"})
    void configurationDesAutresServices(String service, String port, String base) {
        String config = rest.getForObject("/" + service + "-default.properties", String.class);
        assertTrue(config.contains(port), config);
        assertTrue(config.contains(base), config);
        assertTrue(config.contains("jwt.issuer-uri: http://localhost:8180/realms/acturisk"), config);
    }

    @Test
    void aucunMotDePasseDansLeDepot() {
        for (String service : new String[]{"policy-service", "claim-service", "billing-service",
                "risk-service", "predictive-scoring"}) {
            String config = rest.getForObject("/" + service + "-docker.properties", String.class);
            assertFalse(config.contains("password"), config);
        }
    }
}
