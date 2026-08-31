package com.ibizabroker.bibliotheque.dto;

import com.ibizabroker.bibliotheque.entity.Users;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Un compte tel que l'API le publie.
 *
 * <p>Ce DTO existe pour une raison precise : l'entite {@link Users} porte le mot
 * de passe, et la renvoyer telle quelle exposait son empreinte BCrypt dans la
 * reponse de {@code POST /authenticate}, dans celle de {@code POST /admin/users}
 * et dans la liste complete des comptes. Une empreinte publiee est une empreinte
 * attaquable hors ligne, sans limite de tentatives et sans trace dans les
 * journaux du serveur.
 *
 * <p>Le champ conserve le nom {@code role} — et non {@code roles} — parce que
 * c'est celui que lisent les clients existants.
 */
@Data
@Schema(description = "Compte utilisateur, sans le mot de passe.")
public class UserResponse {

    @Schema(description = "Identifiant du compte.", example = "1")
    private Integer userId;

    @Schema(description = "Identifiant de connexion, unique et sensible a la casse.", example = "admin")
    private String username;

    @Schema(description = "Nom affiche.", example = "Administrateur")
    private String name;

    @Schema(description = "Roles portes par le compte.")
    private Set<RoleResponse> role;

    public static UserResponse de(Users utilisateur) {
        UserResponse reponse = new UserResponse();
        reponse.setUserId(utilisateur.getUserId());
        reponse.setUsername(utilisateur.getUsername());
        reponse.setName(utilisateur.getName());

        Set<RoleResponse> roles = new LinkedHashSet<>();
        if (utilisateur.getRole() != null) {
            utilisateur.getRole().forEach(role -> roles.add(RoleResponse.de(role)));
        }
        reponse.setRole(roles);
        return reponse;
    }
}
