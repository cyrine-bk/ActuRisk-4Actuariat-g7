package com.awd.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Securite Keycloak CENTRALISEE a la Gateway (cours "Securiser les microservices avec Keycloak",
 * approche A : la Gateway verifie le jeton et les roles, les microservices ne sont pas securises un par un).
 *
 * La Gateway est un resource server : elle verifie pour chaque requete la signature, l'emetteur (iss)
 * et l'expiration (exp) du jeton JWT emis par Keycloak, puis les roles du REALM (realm_access.roles).
 * Spring Cloud Gateway est reactive : on utilise WebFlux Security (SecurityWebFilterChain).
 *
 * Roles du realm ActuRiskRealm :
 *   ASSURE        declarer un sinistre
 *   GESTIONNAIRE  instruire un sinistre (modifier, changer le statut)
 *   ADMIN         toutes les operations (dont la suppression)
 *
 * Les regles sont lues dans l'ordre : la plus precise d'abord.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain filterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable) // API sans session, protegee par jeton
                .authorizeExchange(ex -> ex
                        // Portail Swagger unifie et documentation OpenAPI de chaque service
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                                "/v3/api-docs/**", "/*/v3/api-docs").permitAll()
                        // Repli du Circuit Breaker et supervision (health, circuitbreakers : voir les tests de la gateway)
                        .pathMatchers("/fallback/**", "/actuator/**").permitAll()
                        // Endpoints de test du claim-service (load balancing, Circuit Breaker)
                        .pathMatchers("/api/claims/hello", "/api/claims/slow").permitAll()
                        // claim-service : regles par methode et par role
                        .pathMatchers(HttpMethod.GET, "/api/claims/**").authenticated()
                        .pathMatchers(HttpMethod.POST, "/api/claims/**").hasAnyRole("ASSURE", "ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/claims/**").hasAnyRole("GESTIONNAIRE", "ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/claims/**").hasAnyRole("GESTIONNAIRE", "ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/claims/**").hasRole("ADMIN")
                        // Tous les autres microservices (billing, policy, risk, scoring) : jeton valide
                        .anyExchange().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(keycloakConverter())))
                .build();
    }

    /**
     * Lit les roles Keycloak. Par defaut Spring ne lit que le claim "scope" : sans ce converter,
     * hasRole("ADMIN") renvoie 403 meme avec un jeton qui contient le role.
     *   realm_access.roles = ["ADMIN"]  ->  autorite Spring ROLE_ADMIN
     */
    @Bean
    public Converter<Jwt, Mono<AbstractAuthenticationToken>> keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        // Authentication.getName() = preferred_username (ex : assure1)
        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();
            Map<String, Object> realm = jwt.getClaimAsMap("realm_access");
            if (realm != null && realm.get("roles") instanceof Collection<?> roles) {
                for (Object role : roles) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            return authorities;
        });
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }
}
