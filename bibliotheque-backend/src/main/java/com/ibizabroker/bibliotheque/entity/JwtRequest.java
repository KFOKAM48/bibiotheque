package com.ibizabroker.bibliotheque.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corps attendu par POST /authenticate.
 *
 * Les setters doivent s'appeler setUsername / setPassword, en miroir exact des
 * getters : nommes setUserName / setUserPassword, Jackson y voyait deux
 * proprietes supplementaires (userName, userPassword) qui se retrouvaient dans
 * l'exemple affiche par Swagger UI.
 */
@Schema(description = "Identifiants de connexion.")
public class JwtRequest {

    @Schema(description = "Identifiant de connexion, sensible a la casse.", example = "admin")
    private String username;

    @Schema(description = "Mot de passe en clair.", example = "admin123")
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
