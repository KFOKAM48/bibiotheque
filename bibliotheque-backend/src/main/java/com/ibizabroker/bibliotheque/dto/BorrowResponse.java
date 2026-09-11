package com.ibizabroker.bibliotheque.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ibizabroker.bibliotheque.entity.Borrow;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * Un emprunt tel que l'API le publie.
 *
 * <p>Les champs de l'entite sont repris a l'identique — {@code borrowId},
 * {@code bookId}, {@code userId} et les trois dates au format {@code dd-MM-yyyy}
 * — et deux libelles s'y ajoutent : {@code bookName} et {@code userName}.
 * Afficher la liste des emprunts imposait sinon au client d'aller chercher
 * chaque titre et chaque nom un par un.
 *
 * <p>{@code enRetard} est calcule a la lecture plutot que stocke : c'est une
 * comparaison entre l'echeance et l'instant present, qui deviendrait fausse des
 * la seconde suivante si on la figeait en base.
 */
@Data
@Schema(description = "Emprunt, avec le titre du livre et le nom de l'adherent.")
public class BorrowResponse {

    @Schema(description = "Identifiant de l'emprunt.", example = "1")
    private Integer borrowId;

    @Schema(description = "Livre emprunte.", example = "1")
    private Integer bookId;

    @Schema(description = "Titre du livre, ou null si le livre a quitte le catalogue.",
            example = "Le Petit Prince")
    private String bookName;

    @Schema(description = "Adherent emprunteur.", example = "2")
    private Integer userId;

    @Schema(description = "Nom de l'adherent.", example = "Alice Ndiaye")
    private String userName;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @Schema(description = "Date de l'emprunt.", example = "31-08-2026", type = "string")
    private Date issueDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @Schema(description = "Echeance, a sept jours de l'emprunt.", example = "07-09-2026", type = "string")
    private Date dueDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @Schema(description = "Date de retour effective ; absente tant que le livre n'est pas rendu.",
            example = "03-09-2026", type = "string")
    private Date returnDate;

    @Schema(description = "Vrai si l'emprunt est encore en cours et l'echeance depassee.", example = "false")
    private boolean enRetard;

    public static BorrowResponse de(Borrow emprunt, String bookName, String userName) {
        BorrowResponse reponse = new BorrowResponse();
        reponse.setBorrowId(emprunt.getBorrowId());
        reponse.setBookId(emprunt.getBookId());
        reponse.setBookName(bookName);
        reponse.setUserId(emprunt.getUserId());
        reponse.setUserName(userName);
        reponse.setIssueDate(emprunt.getIssueDate());
        reponse.setDueDate(emprunt.getDueDate());
        reponse.setReturnDate(emprunt.getReturnDate());
        reponse.setEnRetard(emprunt.getReturnDate() == null
                && emprunt.getDueDate() != null
                && emprunt.getDueDate().before(new Date()));
        return reponse;
    }
}
