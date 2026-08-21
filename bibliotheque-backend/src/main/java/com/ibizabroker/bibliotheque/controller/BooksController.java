package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.entity.Books;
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

                    La suppression ne verifie ni les emprunts ni les reservations en cours :
                    s'il en existe, la contrainte de cle etrangere fait echouer la requete en 500.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Livre supprime : {\"deleted\": true}"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Authentifie mais sans le role Admin"),
            @ApiResponse(responseCode = "404", description = "Aucun livre avec cet identifiant")
    })
    public ResponseEntity<Map<String, Boolean>> deleteBook(@PathVariable Integer id) {
        Books book = booksRepository.findById(id).orElseThrow(() -> new NotFoundException("Book with id "+ id +" does not exist."));

        booksRepository.delete(book);
        Map<String, Boolean> response = new HashMap<>();
        response.put("deleted", Boolean.TRUE);
        return ResponseEntity.ok(response);
    }
}
