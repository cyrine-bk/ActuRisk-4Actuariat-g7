package com.awd.policy.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI policyOpenApi() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("jeton", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("jeton"))
                .info(new Info()
                        .title("Policy Service API")
                        .version("1.0.0")
                        .description("Gestion des formules, de leurs garanties et des contrats d'assurance sante " +
                                "(une formule contient plusieurs garanties et peut etre souscrite par plusieurs contrats)."));
    }
}
