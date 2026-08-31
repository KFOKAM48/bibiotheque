package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Reponse de {@code POST /authenticate} : le jeton, et le compte auquel il
 * correspond.
 *
 * <p>Le compte est publie sous forme de {@link UserResponse} et non d'entite :
 * la reponse contenait auparavant l'empreinte BCrypt du mot de passe, envoyee au
 * navigateur a chaque connexion.
 */
@Schema(description = "Jeton JWT et compte associe.")
public class JwtResponse {

    @Schema(description = "Compte authentifie, avec ses roles.")
    private final UserResponse user;

    @Schema(description = "Jeton a placer dans l'en-tete Authorization: Bearer <jeton>.")
    private final String jwtToken;

    public JwtResponse(UserResponse user, String jwtToken) {
        this.user = user;
        this.jwtToken = jwtToken;
    }

    public UserResponse getUser() {
        return user;
    }

    public String getJwtToken() {
        return jwtToken;
    }
}
