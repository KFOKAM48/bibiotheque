package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Designation d'un role dans un corps de requete : par identifiant, ou a defaut
 * par nom.
 *
 * <p>Le role designe doit deja exister. Ouvrir la creation de roles a cette
 * route reviendrait a laisser un client inventer ses propres habilitations.
 */
@Data
@Schema(description = "Reference a un role existant : roleId, ou a defaut roleName.")
public class RoleReference {

    @Schema(description = "Identifiant du role. Prime sur roleName quand les deux sont fournis.", example = "1")
    private Integer roleId;

    @Schema(description = "Nom du role, sensible a la casse.", example = "User")
    private String roleName;
}
