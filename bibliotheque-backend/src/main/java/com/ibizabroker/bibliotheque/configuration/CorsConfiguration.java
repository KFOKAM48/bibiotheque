package com.ibizabroker.bibliotheque.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Regles CORS appliquees a toute l'API.
 *
 * <p><b>PATCH manquait dans la liste des methodes.</b> Le navigateur envoie une
 * requete OPTIONS de controle prealable avant tout PATCH ; la reponse ne citant
 * pas la methode, il refusait l'appel sans jamais le transmettre. Concretement,
 * {@code PATCH /api/reservations/{id}/annuler} — la seule facon d'annuler une
 * reservation — etait injoignable depuis le frontend, tout en fonctionnant
 * parfaitement sous cURL, ou aucun controle prealable n'a lieu.
 *
 * <p>Les origines sont configurables par {@code app.cors.allowed-origins}. Le
 * defaut couvre le poste de developpement ; en production, on y pose le domaine
 * du frontend. Un motif ouvert combine a {@code allowCredentials(true)} laisse
 * n'importe quel site appeler l'API avec les cookies de la victime.
 */
@Configuration
public class CorsConfiguration {

    private static final String[] METHODES = {"GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"};

    private final String[] originesAutorisees;

    public CorsConfiguration(
            @Value("${app.cors.allowed-origins:http://localhost:4200,http://localhost}") String[] originesAutorisees) {
        this.originesAutorisees = originesAutorisees;
    }

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedMethods(METHODES)
                        .allowedHeaders("*")
                        .allowedOriginPatterns(originesAutorisees)
                        .allowCredentials(true)
                        // Duree de mise en cache du controle prealable : une heure
                        // sans re-demander OPTIONS avant chaque PATCH ou DELETE.
                        .maxAge(3600);
            }
        };
    }
}
