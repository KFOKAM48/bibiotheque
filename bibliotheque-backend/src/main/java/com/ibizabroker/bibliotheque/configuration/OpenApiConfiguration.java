package com.ibizabroker.bibliotheque.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation interactive de l'API, servie sur /swagger-ui.html.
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
                                Gestion de bibliotheque : livres, utilisateurs, emprunts et reservations.

                                **Pour essayer les routes protegees :**
                                1. Appelez `POST /authenticate` avec `{"username":"admin","password":"admin123"}`.
                                2. Copiez le champ `jwtToken` de la reponse.
                                3. Cliquez sur **Authorize** en haut a droite et collez-le.

                                **Comptes crees par les migrations** (identifiants sensibles a la casse) :

                                | Identifiant | Mot de passe | Role |
                                |---|---|---|
                                | `admin` | `admin123` | Admin |
                                | `A1` | `a1123` | User |
                                | `A2` | `a2123` | User |
                                | `A3` | `a3123` | User |

                                **Habilitations.** `POST /authenticate` est la seule route ouverte :
                                toutes les autres exigent un jeton. Les routes `/admin/**` reclament en
                                plus le role `Admin`, sauf la consultation du catalogue
                                (`GET /admin/books`, `GET /admin/books/{id}`), la liste des roles
                                (`GET /admin/roles`) et le changement de son propre mot de passe.

                                Sur `/borrow/**` et `/api/reservations/**`, un adherent n'agit et ne
                                consulte que ses propres enregistrements ; un administrateur agit sur
                                ceux de tout le monde. `GET /me` renvoie le compte du porteur du
                                jeton.""")
                        .version("v1")
                        .contact(new Contact().name("Bibliotheque"))
                        .license(new License().name("Usage pedagogique")))
                // Pas de .servers(...) en dur : springdoc deduit alors l'URL du
                // serveur de la requete courante. Une liste figee sur le port 8080
                // envoyait le bouton "Try it out" dans le vide des que BACKEND_PORT
                // etait autre chose (8090 dans le .env), et ne marchait pas non plus
                // derriere nginx.
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Jeton renvoye par POST /authenticate")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
