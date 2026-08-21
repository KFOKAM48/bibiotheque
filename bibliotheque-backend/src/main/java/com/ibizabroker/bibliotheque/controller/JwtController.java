package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.JwtRequest;
import com.ibizabroker.bibliotheque.entity.JwtResponse;
import com.ibizabroker.bibliotheque.service.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin
//@RequestMapping("/")
@Tag(name = "Authentification", description = "Obtention du jeton JWT.")
public class JwtController {

    @Autowired
    private JwtService jwtService;

    // @SecurityRequirements vide annule, pour cette seule operation, l'exigence
    // de jeton declaree globalement dans OpenApiConfiguration : c'est justement
    // la route qu'on appelle quand on n'en a pas encore.
    @PostMapping("/authenticate")
    @SecurityRequirements
    @Operation(summary = "Se connecter et obtenir un jeton",
            description = """
                    Verifie le couple identifiant / mot de passe et renvoie un jeton JWT (HS512)
                    valable 5 heures, accompagne de l'utilisateur et de ses roles.

                    Le jeton se colle ensuite dans le bouton **Authorize** de Swagger UI, ou
                    s'envoie a la main dans l'en-tete `Authorization: Bearer <jeton>`.

                    Les identifiants sont sensibles a la casse.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Jeton genere : champ jwtToken de la reponse"),
            @ApiResponse(responseCode = "400", description = "Corps de requete illisible : JSON malforme"),
            @ApiResponse(responseCode = "401", description = "Identifiant inconnu ou mot de passe incorrect (INVALID_CREDENTIALS)")
    })
    public JwtResponse createJwtToken(@RequestBody JwtRequest jwtRequest) throws Exception {
        return jwtService.createJwtToken(jwtRequest);
    }
}
