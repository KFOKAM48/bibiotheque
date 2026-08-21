package com.ibizabroker.bibliotheque.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger/OpenAPI pour la documentation des endpoints.
 * 
 * Permet d'accéder à la documentation interactive via :
 * - http://localhost:8080/swagger-ui.html (interface graphique)
 * - http://localhost:8080/v3/api-docs (JSON brut)
 */
@Configuration
public class SwaggerConfiguration {

    /**
     * Configure les informations générales de l'API.
     * 
     * @return l'objet OpenAPI configuré
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Bibliothèque - Module Réservation")
                        .version("1.0.0")
                        .description("API REST pour la gestion des réservations de livres dans la bibliothèque")
                        .contact(new Contact()
                                .name("KFOKAM48 Batch 2")
                                .email("contact@ibizabroker.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}
