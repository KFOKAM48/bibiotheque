package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Corps de {@code POST} et {@code PUT} sur {@code /admin/books}.
 *
 * <p>La borne {@code @Min(0)} n'est pas cosmetique. RG-01 juge un livre
 * reservable a {@code noOfCopies <= 0} : un stock negatif accepte en base
 * rendait reservable un livre dont le catalogue affichait « -5 exemplaires »,
 * et l'incoherence se propageait jusqu'au module Reservation.
 */
@Data
@Schema(description = "Livre a creer ou a modifier.")
public class BookRequest {

    @NotBlank(message = "le champ bookName est obligatoire")
    @Size(max = 255, message = "255 caracteres au maximum")
    @Schema(description = "Titre.", example = "Le Petit Prince")
    private String bookName;

    @NotBlank(message = "le champ bookAuthor est obligatoire")
    @Size(max = 255, message = "255 caracteres au maximum")
    @Schema(description = "Auteur.", example = "Antoine de Saint-Exupery")
    private String bookAuthor;

    @Size(max = 255, message = "255 caracteres au maximum")
    @Schema(description = "Genre. Facultatif.", example = "Conte")
    private String bookGenre;

    @NotNull(message = "le champ noOfCopies est obligatoire")
    @Min(value = 0, message = "le nombre d'exemplaires ne peut pas etre negatif")
    @Schema(description = "Nombre d'exemplaires en rayon.", example = "5")
    private Integer noOfCopies;
}
