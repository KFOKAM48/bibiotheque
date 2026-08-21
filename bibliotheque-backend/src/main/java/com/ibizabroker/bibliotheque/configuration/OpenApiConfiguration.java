package com.ibizabroker.bibliotheque.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declare l'authentification JWT aupres de Swagger, ce qui fait apparaitre le
 * bouton "Authorize" (cadenas) dans l'interface. Le jeton est ensuite envoye
 * dans l'en-tete Authorization: Bearer ..., format attendu par JwtRequestFilter.
 */
@Configuration
public class OpenApiConfiguration {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI bibliothequeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Bibliotheque - API")
                        .description("Gestion de bibliotheque : livres, emprunts et reservations.")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Coller le contenu du champ jwtToken renvoye par POST /authenticate."
                                        + " Ne pas prefixer par \"Bearer\", Swagger s'en charge.")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
}
