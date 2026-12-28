package com.awd.configserver;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifie les vrais fichiers de config-repo : valeurs fusionnees, le fichier le plus precis gagne. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigRepoTest {

    @Autowired
    private TestRestTemplate rest;

    @ParameterizedTest
    @CsvSource({
            "billing-service,    default, billing_db,                  localhost,  http://localhost:8761",
            "policy-service,     default, policy_db,                   localhost,  http://localhost:8761",
            "claim-service,      default, claim_db,                    localhost,  http://localhost:8761",
            "risk-service,       default, risk_db,                     localhost,  http://localhost:8761",
            "predictive-scoring, default, mongodb://localhost:27017,   localhost,  http://localhost:8761",
            "billing-service,    docker,  billing-mysql,               rabbitmq,   http://eureka:8761",
            "policy-service,     docker,  policy-postgres,             rabbitmq,   http://eureka:8761",
            "claim-service,      docker,  claim-postgres,              rabbitmq,   http://eureka:8761",
            "risk-service,       docker,  risk-postgres,               rabbitmq,   http://eureka:8761",
            "predictive-scoring, docker,  mongodb://scoring-mongo:27017, rabbitmq, http://eureka:8761"})
    void configurationParServiceEtProfil(String service, String profil, String base, String rabbit, String eureka) {
        String config = rest.getForObject("/" + service + "-" + profil + ".properties?resolvePlaceholders=false", String.class);
        assertTrue(config.contains(base), config);
        assertTrue(config.lines().anyMatch(l -> l.startsWith("spring.rabbitmq.host: ") && l.contains(rabbit)), config);
        assertTrue(config.lines().anyMatch(l -> l.startsWith("eureka.client.service-url.defaultZone: ") && l.contains(eureka)), config);
        assertTrue(config.contains("/realms/acturisk"), config);
    }
}
