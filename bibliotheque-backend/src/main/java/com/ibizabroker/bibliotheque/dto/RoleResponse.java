package com.ibizabroker.bibliotheque.dto;

import com.ibizabroker.bibliotheque.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** Un role, tel qu'il apparait dans les reponses de l'API. */
@Data
@Schema(description = "Habilitation fonctionnelle d'un compte.")
public class RoleResponse {

    @Schema(description = "Identifiant du role.", example = "1")
    private Integer roleId;

    @Schema(description = "Nom du role, sensible a la casse.", example = "Admin")
    private String roleName;

    public static RoleResponse de(Role role) {
        RoleResponse reponse = new RoleResponse();
        reponse.setRoleId(role.getRoleId());
        reponse.setRoleName(role.getRoleName());
        return reponse;
    }
}
