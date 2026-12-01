package fr.acturisk.risque.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    /**
     * Serveur relatif "/" : "Try it out" appelle l'hôte de la page Swagger.
     * - depuis http://localhost:8090/swagger-ui.html -> les requêtes passent par la gateway
     * - depuis http://localhost:8084/swagger-ui.html -> appel direct du service
     */
    @Bean
    public OpenAPI riskServiceOpenAPI() {
        return new OpenAPI().addServersItem(new Server().url("/"));
    }
}
