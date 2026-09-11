package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Corps de {@code PUT /admin/users/{id}/password}. */
@Data
@Schema(description = "Nouveau mot de passe.")
public class PasswordChangeRequest {

    /**
     * Mot de passe actuel. Exige quand l'appelant change le sien : un jeton
     * vole, ou un poste laisse ouvert, ne doit pas suffire a verrouiller le
     * compte de son proprietaire. Un administrateur agissant sur le compte d'un
     * tiers ne le connait pas et n'a pas a le fournir.
     */
    @Schema(description = "Mot de passe actuel. Obligatoire quand on change le sien, ignore sinon.",
            example = "alice123")
    private String motDePasseActuel;

    @NotBlank(message = "le champ nouveauMotDePasse est obligatoire")
    @Size(min = 4, max = 72, message = "entre 4 et 72 caracteres")
    @Schema(description = "Nouveau mot de passe en clair.", example = "alice456")
    private String nouveauMotDePasse;
}
