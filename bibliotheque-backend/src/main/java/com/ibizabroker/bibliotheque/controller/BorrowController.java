package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.configuration.AppelantCourant;
import com.ibizabroker.bibliotheque.dto.BorrowRequest;
import com.ibizabroker.bibliotheque.dto.BorrowResponse;
import com.ibizabroker.bibliotheque.dto.ReturnRequest;
import com.ibizabroker.bibliotheque.service.BorrowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/borrow")
@Tag(name = "Emprunts", description = "Emprunt et retour des livres. Jeton obligatoire ; "
        + "un adherent n'agit que sur ses propres emprunts, un administrateur sur ceux de tous.")
public class BorrowController {

    private final BorrowService borrowService;

    private final AppelantCourant appelant;

    public BorrowController(BorrowService borrowService, AppelantCourant appelant) {
        this.borrowService = borrowService;
        this.appelant = appelant;
    }

    @PostMapping
    @Operation(summary = "Emprunter un livre",
            description = """
                    Enregistre un emprunt pour le couple userId / bookId envoye, decremente le
                    nombre d'exemplaires, pose la date du jour et une echeance a +7 jours.

                    Si l'adherent avait une reservation active sur ce livre, elle passe en HONOREE.

                    Repond 201 avec l'emprunt cree. Livre sans exemplaire disponible : 409.
                    Exemplaire deja promis a un autre reservataire : 409 (RG-07).""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Emprunt enregistre, renvoye avec ses dates"),
            @ApiResponse(responseCode = "400", description = "Champ userId ou bookId manquant"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Emprunt demande au nom d'un autre adherent"),
            @ApiResponse(responseCode = "404", description = "userId ou bookId inconnu"),
            @ApiResponse(responseCode = "409", description = "Aucun exemplaire disponible, ou exemplaire reserve")
    })
    public ResponseEntity<BorrowResponse> borrowBook(@RequestBody BorrowRequest demande) {
        // userId nul passe : c'est au service de repondre 400, pas ici 403.
        if (demande != null) {
            appelant.exigerDAgirPour(demande.getUserId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(borrowService.emprunter(demande));
    }

    @GetMapping
    @Operation(summary = "Lister les emprunts",
            description = "Renvoie tous les emprunts, en cours comme rendus. Reserve aux administrateurs : "
                    + "un adherent consulte les siens par /borrow/user/{son id}.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des emprunts"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin")
    })
    public List<BorrowResponse> getAllBorrow() {
        // La liste complete nomme qui detient quoi : elle reste aux administrateurs.
        // Un adherent passe par /borrow/user/{son id}.
        appelant.exigerLeRoleAdmin();
        return borrowService.listerTout();
    }

    @PutMapping
    @Operation(summary = "Rendre un livre",
            description = """
                    Marque l'emprunt comme rendu (returnDate = maintenant) et remet un exemplaire
                    en stock. Seul borrowId est lu dans le corps de la requete.

                    Si des adherents attendent ce livre, le premier de la file voit sa
                    reservation passer de EN_ATTENTE a DISPONIBLE.

                    Rendre deux fois le meme emprunt est refuse en 409.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Emprunt clos, renvoye avec sa date de retour"),
            @ApiResponse(responseCode = "400", description = "Champ borrowId manquant"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Retour d'un emprunt detenu par un autre adherent"),
            @ApiResponse(responseCode = "404", description = "borrowId inconnu, ou livre associe disparu"),
            @ApiResponse(responseCode = "409", description = "Emprunt deja rendu")
    })
    public BorrowResponse returnBook(@RequestBody ReturnRequest demande) {
        appelant.exigerDAgirPour(proprietaireDeLEmprunt(demande));
        return borrowService.rendre(demande);
    }

    @GetMapping("user/{id}")
    @Operation(summary = "Emprunts d'un adherent",
            description = "Historique des emprunts d'un utilisateur. Identifiant inconnu : liste vide, pas de 404. "
                    + "Un adherent ne peut demander que la sienne.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Emprunts de cet adherent"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Liste demandee pour un autre adherent")
    })
    public List<BorrowResponse> booksBorrowedByUser(@PathVariable Integer id) {
        appelant.exigerDAgirPour(id);
        return borrowService.listerParAdherent(id);
    }

    @GetMapping("book/{id}")
    @Operation(summary = "Historique d'un livre",
            description = "Tous les emprunts qui ont porte sur ce livre, emprunteurs compris. "
                    + "Reserve aux administrateurs. Identifiant inconnu : liste vide, pas de 404.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Emprunts de ce livre"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin")
    })
    public List<BorrowResponse> bookBorrowHistory(@PathVariable Integer id) {
        // L'historique d'un livre nomme tous ses emprunteurs successifs.
        appelant.exigerLeRoleAdmin();
        return borrowService.listerParLivre(id);
    }

    /**
     * Detenteur de l'emprunt vise, ou {@code null} quand la requete ne designe
     * rien d'identifiable.
     *
     * <p>Renvoyer {@code null} laisse passer l'habilitation et confie la reponse
     * au service : un borrowId absent doit ressortir en 400 et un borrowId
     * inconnu en 404, pas en 403 — un refus d'acces sur un identifiant qui
     * n'existe pas apprendrait a l'appelant qu'il existe.
     */
    private Integer proprietaireDeLEmprunt(ReturnRequest demande) {
        if (demande == null || demande.getBorrowId() == null) {
            return null;
        }
        return borrowService.detenteur(demande.getBorrowId());
    }
}
