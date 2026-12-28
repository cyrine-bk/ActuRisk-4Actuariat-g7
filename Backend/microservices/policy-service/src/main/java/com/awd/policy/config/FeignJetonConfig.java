package com.awd.policy.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Recopie le jeton de la requete recue sur chaque appel OpenFeign : predictive-scoring l'exige aussi. */
@Configuration
public class FeignJetonConfig {

    @Bean
    public RequestInterceptor bearerRelay() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                String jeton = attrs.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (jeton != null) {
                    template.header(HttpHeaders.AUTHORIZATION, jeton);
                }
            }
        };
    }
}
