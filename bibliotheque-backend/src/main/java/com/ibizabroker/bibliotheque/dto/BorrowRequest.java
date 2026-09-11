package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Corps de {@code POST /borrow}.
 *
 * <p>Les deux champs sont controles par le service et non par Bean Validation :
 * le message doit nommer un seul champ a la fois, dans l'ordre ou le metier les
 * examine, ce qu'un rapport de validation groupe ne garantit pas.
 */
@Data
@Schema(description = "Demande d'emprunt.")
public class BorrowRequest {

    @Schema(description = "Adherent emprunteur. Un adherent ne peut emprunter que pour lui-meme.", example = "2")
    private Integer userId;

    @Schema(description = "Livre emprunte.", example = "1")
    private Integer bookId;
}
