package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

/**
 * Corps de {@code POST /admin/users}.
 *
 * <p>Trois exigences que l'entite {@code Users} ne portait pas :
 * <ul>
 *   <li>un mot de passe non vide — {@code passwordEncoder.encode("")} chiffrait
 *       sans broncher une chaine vide, produisant un compte dont personne ne
 *       connait le mot de passe mais dont l'empreinte est celle du vide ;</li>
 *   <li>au moins un role — un compte sans role s'authentifie mais ne porte
 *       aucune autorite : toutes les routes lui repondent 403 ;</li>
 *   <li>une longueur de mot de passe bornee a 72 octets, limite au-dela de
 *       laquelle BCrypt tronque en silence.</li>
 * </ul>
 */
@Data
@Schema(description = "Compte a creer.")
public class UserCreateRequest {

    @NotBlank(message = "le champ username est obligatoire")
    @Size(max = 255, message = "255 caracteres au maximum")
    @Schema(description = "Identifiant de connexion, unique et sensible a la casse.", example = "alice")
    private String username;

    @NotBlank(message = "le champ name est obligatoire")
    @Size(max = 255, message = "255 caracteres au maximum")
    @Schema(description = "Nom affiche.", example = "Alice Ndiaye")
    private String name;

    @NotBlank(message = "le champ password est obligatoire")
    @Size(min = 4, max = 72, message = "entre 4 et 72 caracteres")
    @Schema(description = "Mot de passe en clair ; il est chiffre en BCrypt avant insertion.", example = "alice123")
    private String password;

    @NotEmpty(message = "au moins un role est obligatoire")
    @Valid
    @Schema(description = "Roles a rattacher, references par roleId ou roleName.")
    private Set<RoleReference> role;
}
