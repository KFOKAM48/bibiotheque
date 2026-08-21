package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/admin")
@Tag(name = "Livres", description = "CRUD des livres. La création, la modification et la suppression exigent le rôle **Admin**.")
public class BooksController {

    @Autowired
    private BooksRepository booksRepository;

    @GetMapping("/books")
    @Operation(summary = "Lister tous les livres", description = "Accessible sans authentification.")
    public List<Books> getAllBooks(){
        return booksRepository.findAll();
    }

    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/books/{id}")
    @Operation(summary = "Détail d'un livre", description = "Rôle requis : **Admin**. Renvoie 404 si le livre n'existe pas.")
    public ResponseEntity<Books> getBookById(@PathVariable Integer id) {
        Books book = booksRepository.findById(id).orElseThrow(() -> new NotFoundException("Book with id "+ id +" does not exist."));
        return ResponseEntity.ok(book);
    }

    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/books")
    @Operation(summary = "Créer un livre", description = "Rôle requis : **Admin**. Exemple de corps : { \"bookName\": \"Le Petit Prince\", \"bookAuthor\": \"Antoine de Saint-Exupéry\", \"bookGenre\": \"Conte\", \"noOfCopies\": 5 }")
    public Books createBook(@RequestBody Books book) {
        return booksRepository.save(book);
    }

    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/books/{id}")
    @Operation(summary = "Modifier un livre", description = "Rôle requis : **Admin**. Renvoie 404 si le livre n'existe pas.")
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
    @Operation(summary = "Supprimer un livre", description = "Rôle requis : **Admin**. Renvoie { \"deleted\": true } et 404 si le livre n'existe pas.")
    public ResponseEntity<Map<String, Boolean>> deleteBook(@PathVariable Integer id) {
        Books book = booksRepository.findById(id).orElseThrow(() -> new NotFoundException("Book with id "+ id +" does not exist."));

        booksRepository.delete(book);
        Map<String, Boolean> response = new HashMap<>();
        response.put("deleted", Boolean.TRUE);
        return ResponseEntity.ok(response);
    }
}
