package com.ibizabroker.bibliotheque.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 403 Forbidden émis par la couche Spring Security (RS-02) : un utilisateur
 * authentifié mais dont le rôle ne permet pas l'action (annotation @PreAuthorize).
 * On écrit un corps JSON avec une message, au lieu du sendError() par défaut
 * dont le champ "message" restait vide dans Swagger.
 *
 * Cette exception (AccessDeniedException de @PreAuthorize) n'est PAS gérée par
 * le GlobalExceptionHandler : elle est interceptée ici, dans le filtre de sécurité.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 403);
        body.put("error", "Forbidden");
        body.put("message", "Accès refusé (RS-02) : votre rôle ne vous autorise pas cette action.");

        objectMapper.writeValue(response.getOutputStream(), body);
    }
}