package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.BookRequest;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@Tag(name = "Livres", description = "Catalogue des livres. Consultation ouverte a tout utilisateur "
        + "authentifie ; ecriture reservee au role Admin.")
public class BooksController {

    private final BookService bookService;

    public BooksController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping("/books")
    @Operation(summary = "Lister les livres",
            description = """
                    Renvoie tout le catalogue, avec pour chaque titre son nombre d'exemplaires
                    disponibles (`noOfCopies`). Un jeton valide suffit : c'est de cette liste que
                    partent l'emprunt et la reservation.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Catalogue complet"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide")
    })
    public List<Books> getAllBooks() {
        return bookService.listerLeCatalogue();
    }

    // Consultation ouverte a tout utilisateur authentifie, comme la liste.
    // Le role Admin etait exige ici et nulle part ailleurs en lecture : un
    // adherent obtenait le livre complet par GET /admin/books mais un 403 sur
    // GET /admin/books/{id}, qui ne revele pourtant pas un champ de plus.
    @GetMapping("/books/{id}")
    @Operation(summary = "Consulter un livre",
            description = "Renvoie un livre par son identifiant. Un jeton valide suffit.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre trouve"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "404", description = "Aucun livre avec cet identifiant")
    })
    public ResponseEntity<Books> getBookById(@PathVariable Integer id) {
        return ResponseEntity.ok(bookService.consulter(id));
    }

    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/books")
    @Operation(summary = "Ajouter un livre",
            description = """
                    Cree un livre. Le corps attend bookName, bookAuthor et noOfCopies ; bookGenre est
                    facultatif et l'identifiant est genere.

                    Le nombre d'exemplaires ne peut pas etre negatif : RG-01 lit ce champ pour juger
                    un livre reservable, un stock negatif y passerait pour une indisponibilite.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Livre cree, renvoye avec son identifiant"),
            @ApiResponse(responseCode = "400", description = "Titre ou auteur vide, exemplaires absents ou negatifs"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin")
    })
    public ResponseEntity<Books> createBook(@Valid @RequestBody BookRequest demande) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookService.creer(demande));
    }

    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/books/{id}")
    @Operation(summary = "Modifier un livre",
            description = "Remplace le titre, l'auteur, le genre et le nombre d'exemplaires du livre designe.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre mis a jour"),
            @ApiResponse(responseCode = "400", description = "Titre ou auteur vide, exemplaires absents ou negatifs"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun livre avec cet identifiant")
    })
    public ResponseEntity<Books> updateBook(@PathVariable Integer id,
                                            @Valid @RequestBody BookRequest demande) {
        return ResponseEntity.ok(bookService.modifier(id, demande));
    }

    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/books/{id}")
    @Operation(summary = "Supprimer un livre",
            description = """
                    Supprime un livre du catalogue, avec son historique d'emprunts clos et de
                    reservations soldees. Repond 200 avec `{"deleted": true}`, et non 204.

                    Un livre encore reserve — statut EN_ATTENTE ou DISPONIBLE — ou detenu par un
                    adherent n'est pas supprimable : la requete repond 409 et nomme ce qui bloque.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre supprime : {\"deleted\": true}"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun livre avec cet identifiant"),
            @ApiResponse(responseCode = "409", description = "Livre encore reserve ou emprunte")
    })
    public ResponseEntity<Map<String, Boolean>> deleteBook(@PathVariable Integer id) {
        bookService.supprimer(id);
        return ResponseEntity.ok(Map.of("deleted", Boolean.TRUE));
    }
}
