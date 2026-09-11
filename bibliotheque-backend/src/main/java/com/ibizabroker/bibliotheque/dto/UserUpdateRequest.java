package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

/**
 * Corps de {@code PUT /admin/users/{id}}.
 *
 * <p>Le mot de passe n'y figure pas : il se change par
 * {@code PUT /admin/users/{id}/password}. Les deux operations n'ont ni les memes
 * conditions d'acces — l'interesse peut changer son propre mot de passe, pas ses
 * roles — ni les memes precautions.
 */
@Data
@Schema(description = "Champs modifiables d'un compte. Le mot de passe a sa propre route.")
public class UserUpdateRequest {

    @NotBlank(message = "le champ username est obligatoire")
    @Size(max = 255, message = "255 caracteres au maximum")
    @Schema(description = "Nouvel identifiant de connexion.", example = "alice")
    private String username;

    @NotBlank(message = "le champ name est obligatoire")
    @Size(max = 255, message = "255 caracteres au maximum")
    @Schema(description = "Nom affiche.", example = "Alice Ndiaye")
    private String name;

    @NotEmpty(message = "au moins un role est obligatoire")
    @Valid
    @Schema(description = "Roles du compte apres modification.")
    private Set<RoleReference> role;
}
