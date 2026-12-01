package fr.acturisk.risque.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JournalRequetesFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(JournalRequetesFilter.class);
    private final String portConfigure;

    public JournalRequetesFilter(@Value("${server.port:8084}") String portConfigure) {
        this.portConfigure = portConfigure;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String portEffectif = determinerPort(request);
        response.setHeader("X-Served-By", "risk-service:" + portEffectif);
        filterChain.doFilter(request, response);
        log.info("Instance risk-service (port {}) : {} {} -> HTTP {}",
                portEffectif, request.getMethod(), request.getRequestURI(), response.getStatus());
    }

    private String determinerPort(HttpServletRequest request) {
        if (!"0".equals(portConfigure)) {
            return portConfigure;
        }
        return request.getLocalPort() > 0 ? String.valueOf(request.getLocalPort()) : "8084";
    }
}
