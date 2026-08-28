package com.ibizabroker.bibliotheque.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Bibliothèque API")
                        .version("1.0.0")
                        .description("API de gestion de bibliothèque — Module Réservation")
                        .contact(new Contact()
                                .name("KFOKAM48 Batch 2")
                                .email("contact@ibizabroker.com")));
    }
}
