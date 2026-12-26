package com.awd.claim.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Ajoute l'en-tete X-Served-By a chaque reponse : on voit quelle instance a traite la requete
 * (utile pour prouver la repartition de charge sur les endpoints CRUD).
 */
@Component
public class InstanceHeaderFilter extends OncePerRequestFilter {

    @Value("${server.port:8083}")
    private String port;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        response.setHeader("X-Served-By", "claim-service:" + port);
        chain.doFilter(request, response);
    }
}
