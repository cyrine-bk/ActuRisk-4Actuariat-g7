package fr.acturisk.risque.configuration;

import feign.RequestInterceptor;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutorService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Transmet le jeton de l’appelant à predictive-scoring, qui l’exige aussi. */
@Configuration
public class FeignJetonConfig {

    @Bean
    public RequestInterceptor bearerRelay() {
        return template -> {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken auth) {
                template.header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.getToken().getTokenValue());
            }
        };
    }

    @Bean(destroyMethod = "shutdown")
    public ExecutorService circuitBreakerExecutor() {
        return new DelegatingSecurityContextExecutorService(Executors.newCachedThreadPool());
    }

    /** Le Circuit Breaker exécute l’appel dans un autre thread : le contexte de sécurité doit l’y suivre. */
    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> circuitBreakerAvecJeton(ExecutorService circuitBreakerExecutor) {
        return factory -> factory.configureExecutorService(circuitBreakerExecutor);
    }
}
