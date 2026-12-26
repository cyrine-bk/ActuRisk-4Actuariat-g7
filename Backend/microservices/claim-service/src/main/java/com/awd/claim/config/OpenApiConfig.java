package com.awd.claim.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    /**
     * - Serveur relatif "/" : "Try it out" appelle l'hote de la page Swagger
     *   (gateway :8090 -> via la gateway ; :8083 -> appel direct du service).
     * - Schema de securite "bearerAuth" : le bouton "Authorize" de Swagger permet de coller
     *   le jeton JWT obtenu aupres de Keycloak ; c'est la GATEWAY qui le valide (pas ce service).
     */
    @Bean
    public OpenAPI claimServiceOpenAPI() {
        return new OpenAPI()
                .addServersItem(new Server().url("/"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
