package com.awd.billing.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Ajoute l'en-tête X-Served-By à chaque réponse : on voit quelle instance a traité la requête
 * (preuve de la répartition de charge entre les deux instances de billing-service).
 */
@Component
public class InstanceHeaderFilter extends OncePerRequestFilter {

    @Value("${server.port}")
    private String port;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        response.setHeader("X-Served-By", "billing-service:" + port);
        chain.doFilter(request, response);
    }
}