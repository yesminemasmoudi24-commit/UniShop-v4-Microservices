package tn.unishop.catalogue.web;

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

/**
 * Ajoute l'en-tête X-Instance (ex. catalogue-service:8093) à chaque réponse et trace la requête.
 * Rôle équivalent au message « c'est moi qui ai répondu ! » du TP : on voit quelle instance
 * a traité chaque requête, donc la répartition de charge de la gateway et de Feign.
 */
@Component
public class InstanceFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(InstanceFilter.class);

    private final String instance;

    public InstanceFilter(@Value("${spring.application.name}") String nom, @Value("${server.port:8080}") String port) {
        this.instance = nom + ":" + port;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse rep, FilterChain chaine)
            throws ServletException, IOException {
        rep.setHeader("X-Instance", instance);
        if (req.getRequestURI().startsWith("/api/") || req.getRequestURI().startsWith("/internal/")) {
            LOG.info("[{}] {} {} - c'est moi qui ai répondu !", instance, req.getMethod(), req.getRequestURI());
        }
        chaine.doFilter(req, rep);
    }
}
