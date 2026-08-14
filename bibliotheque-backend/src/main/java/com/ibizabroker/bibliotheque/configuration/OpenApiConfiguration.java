package com.ibizabroker.bibliotheque.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Documentation interactive de l'API : http://localhost:8080/swagger-ui.html
 *
 * Le schema de securite declare ici fait apparaitre le bouton "Authorize" de
 * Swagger UI. On y colle le jwtToken renvoye par POST /authenticate, et toutes
 * les requetes suivantes partent avec l'en-tete Authorization: Bearer ...
 */
@Configuration
public class OpenApiConfiguration {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI bibliothequeOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Bibliotheque")
                        .description("""
                                Gestion de bibliotheque : livres, utilisateurs et emprunts.

                                **Pour essayer les routes protegees :**
                                1. Appelez `POST /authenticate` avec `{"username":"admin","password":"admin123"}`.
                                2. Copiez le champ `jwtToken` de la reponse.
                                3. Cliquez sur **Authorize** en haut a droite et collez-le.

                                Les routes `/admin/**` exigent le role `Admin`.""")
                        .version("v1")
                        .contact(new Contact().name("Bibliotheque"))
                        .license(new License().name("Usage pedagogique")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Acces direct au backend"),
                        new Server().url("http://localhost:4200/api").description("Via nginx (comme le fait l'interface)")))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Jeton renvoye par POST /authenticate")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
