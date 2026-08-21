package com.ibizabroker.bibliotheque.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI customOpenAPI() {
        SecurityScheme jwtScheme = new SecurityScheme();
        jwtScheme.setType(SecurityScheme.Type.HTTP);
        jwtScheme.setScheme("bearer");
        jwtScheme.setBearerFormat("JWT");
        jwtScheme.setIn(SecurityScheme.In.HEADER);
        jwtScheme.setName("Authorization");

        return new OpenAPI()
                .info(new Info().title("Bibliothèque API").version("1.0"))
                .components(new Components().addSecuritySchemes("bearerAuth", jwtScheme));
    }
}
