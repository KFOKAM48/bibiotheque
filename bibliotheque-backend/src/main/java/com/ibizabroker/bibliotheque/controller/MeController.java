package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.configuration.AppelantCourant;
import com.ibizabroker.bibliotheque.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Le compte du porteur du jeton.
 *
 * <p>Sans cette route, un client qui a perdu la reponse de connexion — un
 * rechargement de page suffit — n'a aucun moyen de retrouver son identifiant ni
 * ses roles : le jeton ne porte que le {@code username}, et
 * {@code GET /admin/users/{id}} est reserve aux administrateurs. Or presque
 * toutes les routes metier reclament un {@code userId} ou un {@code adherentId}.
 */
@RestController
@Tag(name = "Utilisateurs", description = "Gestion des comptes et des roles. Jeton obligatoire, "
        + "role Admin sauf mention contraire.")
public class MeController {

    private final AppelantCourant appelant;

    public MeController(AppelantCourant appelant) {
        this.appelant = appelant;
    }

    @GetMapping("/me")
    @Operation(summary = "Consulter son propre compte",
            description = "Renvoie le compte correspondant au jeton presente, avec ses roles. "
                    + "Aucun role particulier n'est exige.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Compte de l'appelant"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Le jeton designe un compte qui n'existe plus")
    })
    public UserResponse moi() {
        return UserResponse.de(appelant.identite());
    }
}
