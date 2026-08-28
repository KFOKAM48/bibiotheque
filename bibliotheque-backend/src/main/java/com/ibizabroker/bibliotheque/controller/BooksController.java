package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@Tag(name = "Livres", description = "Catalogue des livres. Role Admin exige, sauf pour la liste.")
public class BooksController {

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BorrowRepository borrowRepository;

    @GetMapping("/books")
    @Operation(summary = "Lister les livres",
            description = """
                    Renvoie tout le catalogue, avec pour chaque titre son nombre d'exemplaires
                    disponibles (`noOfCopies`). Seule route du groupe qui n'exige pas le role Admin :
                    un jeton valide suffit.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catalogue complet"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide")
    })
    public List<Books> getAllBooks(){
        return booksRepository.findAll();
    }

    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/books/{id}")
    @Operation(summary = "Consulter un livre",
            description = "Renvoie un livre par son identifiant.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre trouve"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun livre avec cet identifiant")
    })
    public ResponseEntity<Books> getBookById(@PathVariable Integer id) {
        Books book = booksRepository.findById(id).orElseThrow(() -> new NotFoundException("Book with id "+ id +" does not exist."));
        return ResponseEntity.ok(book);
    }

    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/books")
    @Operation(summary = "Ajouter un livre",
            description = "Cree un livre. Le corps attend bookName, bookAuthor, bookGenre et noOfCopies ; l'identifiant est genere.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre cree, renvoye avec son identifiant"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin")
    })
    public Books createBook(@RequestBody Books book) {
        return booksRepository.save(book);
    }

    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/books/{id}")
    @Operation(summary = "Modifier un livre",
            description = "Remplace le titre, l'auteur, le genre et le nombre d'exemplaires du livre designe.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre mis a jour"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun livre avec cet identifiant")
    })
    public ResponseEntity<Books> updateBook(@PathVariable Integer id, @RequestBody Books bookDetails) {
        Books book = booksRepository.findById(id).orElseThrow(() -> new NotFoundException("Book with id "+ id +" does not exist."));

        book.setBookName(bookDetails.getBookName());
        book.setBookAuthor(bookDetails.getBookAuthor());
        book.setBookGenre(bookDetails.getBookGenre());
        book.setNoOfCopies(bookDetails.getNoOfCopies());

        Books updatedBook = booksRepository.save(book);
        return ResponseEntity.ok(updatedBook);
    }

    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/books/{id}")
    @Operation(summary = "Supprimer un livre",
            description = """
                    Supprime un livre du catalogue. Repond 200 avec `{"deleted": true}`, et non 204.

                    Un livre encore reference par une reservation ou un emprunt n'est pas
                    supprimable : la requete repond 409 et nomme ce qui bloque.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre supprime : {\"deleted\": true}"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun livre avec cet identifiant"),
            @ApiResponse(responseCode = "409", description = "Livre encore reserve ou emprunte")
    })
    public ResponseEntity<Map<String, Boolean>> deleteBook(@PathVariable Integer id) {
        Books book = booksRepository.findById(id).orElseThrow(() -> new NotFoundException("Book with id "+ id +" does not exist."));

        refuserSiEncoreReference(book);

        booksRepository.delete(book);
        Map<String, Boolean> response = new HashMap<>();
        response.put("deleted", Boolean.TRUE);
        return ResponseEntity.ok(response);
    }

    /**
     * Refuse la suppression d'un livre encore reserve, ou encore detenu par un
     * adherent.
     *
     * <p>Une reservation subsistante violait la cle etrangere
     * {@code fk_reservation_book} : la requete ressortait en 500, avec une trace,
     * et le client ne pouvait pas distinguer une panne d'un refus legitime. Toute
     * reservation bloque, quel que soit son statut : la contrainte porte sur la
     * ligne, pas sur son etat metier.
     *
     * <p>Les emprunts, eux, se lisent differemment. La table {@code borrow} ne
     * porte aucune cle etrangere, donc rien n'echouait — mais supprimer un livre
     * qu'un adherent detient encore fait disparaitre du catalogue un exemplaire
     * bel et bien sorti. Seuls les emprunts <b>en cours</b> bloquent donc, ceux
     * dont la date de retour n'est pas posee.
     *
     * <p>Un emprunt clos, lui, laisse passer la suppression : aucune route ne
     * permet d'effacer un emprunt, et bloquer sur l'historique rendrait
     * definitivement indelebile tout livre ayant un jour ete emprunte. Les lignes
     * d'historique restent alors orphelines — sans consequence fonctionnelle
     * aujourd'hui, mais c'est bien l'absence de cle etrangere sur {@code borrow}
     * qu'il faudrait corriger pour traiter le sujet au fond.
     */
    private void refuserSiEncoreReference(Books book) {
        long reservations = reservationRepository.findByLivreBookId(book.getBookId()).size();
        if (reservations > 0) {
            throw new BusinessRuleException("Le livre \"" + book.getBookName() + "\" porte encore "
                    + reservations + " reservation(s) : annulez-les ou supprimez-les avant de le retirer du catalogue.");
        }

        long empruntsEnCours = borrowRepository.findByBookId(book.getBookId()).stream()
                .filter(emprunt -> emprunt.getReturnDate() == null)
                .count();
        if (empruntsEnCours > 0) {
            throw new BusinessRuleException("Le livre \"" + book.getBookName() + "\" fait l'objet de "
                    + empruntsEnCours + " emprunt(s) en cours : attendez leur retour avant de le retirer du catalogue.");
        }
    }
}
