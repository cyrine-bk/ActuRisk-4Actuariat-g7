package com.awd.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Objects;

/**
 * Transmet l'identite de l'utilisateur authentifie aux microservices (en-tete X-User-Name).
 *
 * Les microservices ne valident plus de jeton : ils font confiance a la gateway. Le filtre supprime
 * d'abord tout X-User-Name envoye par le client, pour empecher l'usurpation d'identite.
 * L'en-tete Authorization est, lui, transmis tel quel par la gateway.
 */
@Component
public class UserHeaderGlobalFilter implements GlobalFilter, Ordered {

    public static final String USER_HEADER = "X-User-Name";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
                .map(context -> context.getAuthentication() == null
                        ? "" : Objects.toString(context.getAuthentication().getName(), ""))
                .defaultIfEmpty("")
                .flatMap(username -> {
                    ServerHttpRequest request = exchange.getRequest().mutate()
                            .headers(headers -> {
                                headers.remove(USER_HEADER);
                                if (!username.isBlank()) {
                                    headers.set(USER_HEADER, username);
                                }
                            })
                            .build();
                    return chain.filter(exchange.mutate().request(request).build());
                });
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
