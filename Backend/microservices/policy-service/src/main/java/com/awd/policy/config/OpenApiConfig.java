package com.awd.policy.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI policyOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Policy Service API")
                        .version("1.0.0")
                        .description("Gestion des formules, de leurs garanties et des contrats d'assurance sante " +
                                "(une formule contient plusieurs garanties et peut etre souscrite par plusieurs contrats)."));
    }
}
