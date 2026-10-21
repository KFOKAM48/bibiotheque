package com.ibizabroker.bibliotheque.configuration;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Renvoie 403 (Forbidden) quand un utilisateur AUTHENTIFIE n'a pas le droit
 * d'effectuer l'action demandee (mauvais role, ou ressource d'un autre adherent).
 * A distinguer de JwtAuthenticationEntryPoint, qui renvoie 401 quand l'identite
 * de l'appelant n'est pas connue (token absent/invalide/expire).
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden");
    }
}
