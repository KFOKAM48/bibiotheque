package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.configuration.AppelantCourant;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.*;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Repository
@RestController
@RequestMapping("/borrow")
@Tag(name = "Emprunts", description = "Emprunt et retour des livres. Jeton obligatoire ; "
        + "un adherent n'agit que sur ses propres emprunts, un administrateur sur ceux de tous.")
public class BorrowController {

    @Autowired
    private BorrowRepository borrowRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private AppelantCourant appelant;

    /** Duree d'un emprunt, en jours. */
    private static final int DUREE_EMPRUNT_JOURS = 7;

    @PostMapping
    @Operation(summary = "Emprunter un livre",
            description = """
                    Enregistre un emprunt pour le couple userId / bookId envoye, decremente le
                    nombre d'exemplaires, pose la date du jour et une echeance a +7 jours.

                    Repond 201 avec l'emprunt cree. Livre sans exemplaire disponible : 409.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Emprunt enregistre, renvoye avec ses dates"),
            @ApiResponse(responseCode = "400", description = "Champ userId ou bookId manquant"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Emprunt demande au nom d'un autre adherent"),
            @ApiResponse(responseCode = "404", description = "userId ou bookId inconnu"),
            @ApiResponse(responseCode = "409", description = "Plus aucun exemplaire disponible")
    })
    public ResponseEntity<Borrow> borrowBook(@RequestBody Borrow borrow) {
        if (borrow.getUserId() == null) {
            throw new IllegalArgumentException("Le champ userId est obligatoire.");
        }
        if (borrow.getBookId() == null) {
            throw new IllegalArgumentException("Le champ bookId est obligatoire.");
        }

        appelant.exigerDAgirPour(borrow.getUserId());

        usersRepository.findById(borrow.getUserId())
                .orElseThrow(() -> new NotFoundException(
                        "Utilisateur avec l'id " + borrow.getUserId() + " introuvable."));

        Books book = booksRepository.findById(borrow.getBookId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + borrow.getBookId() + " introuvable."));

        // Rupture de stock : un refus, donc un 409. C'etait auparavant un 200
        // accompagne d'une phrase en anglais, alors qu'aucun emprunt n'etait
        // enregistre — tout client se fiant au code HTTP croyait l'operation
        // reussie. Le test noOfCopies == null couvre les livres crees sans
        // nombre d'exemplaires, que POST /admin/books accepte encore.
        if (book.getNoOfCopies() == null || book.getNoOfCopies() < 1) {
            throw new BusinessRuleException("Le livre \"" + book.getBookName()
                    + "\" n'a plus d'exemplaire disponible.");
        }

        book.borrowBook();
        booksRepository.save(book);

        Date currentDate = new Date();
        Calendar echeance = Calendar.getInstance();
        echeance.setTime(currentDate);
        echeance.add(Calendar.DATE, DUREE_EMPRUNT_JOURS);

        borrow.setIssueDate(currentDate);
        borrow.setDueDate(echeance.getTime());
        borrow.setReturnDate(null);

        return ResponseEntity.status(HttpStatus.CREATED).body(borrowRepository.save(borrow));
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
    public List<Borrow> getAllBorrow() {
        // La liste complete nomme qui detient quoi : elle reste aux administrateurs.
        // Un adherent passe par /borrow/user/{son id}.
        appelant.exigerLeRoleAdmin();
        return borrowRepository.findAll();
    }

    @PutMapping
    @Operation(summary = "Rendre un livre",
            description = """
                    Marque l'emprunt comme rendu (returnDate = maintenant) et remet un exemplaire
                    en stock. Seul borrowId est lu dans le corps de la requete.

                    Si des adherents attendent ce livre, le premier de la file voit sa
                    reservation passer de EN_ATTENTE a DISPONIBLE.""")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Emprunt clos, renvoye avec sa date de retour"),
            @ApiResponse(responseCode = "400", description = "Champ borrowId manquant"),
            @ApiResponse(responseCode = "401", description = "Jeton absent, expire ou invalide"),
            @ApiResponse(responseCode = "403", description = "Retour d'un emprunt detenu par un autre adherent"),
            @ApiResponse(responseCode = "404", description = "borrowId inconnu, ou livre associe disparu")
    })
    public Borrow returnBook(@RequestBody Borrow borrow) {
        if (borrow.getBorrowId() == null) {
            throw new IllegalArgumentException("Le champ borrowId est obligatoire.");
        }

        Borrow borrowBook = borrowRepository.findById(borrow.getBorrowId())
                .orElseThrow(() -> new NotFoundException(
                        "Emprunt avec l'id " + borrow.getBorrowId() + " introuvable."));

        appelant.exigerDAgirPour(borrowBook.getUserId());

        // Le livre peut avoir disparu du catalogue : `borrow` ne porte aucune cle
        // etrangere, un emprunt clos survit donc a la suppression de son livre.
        Books book = booksRepository.findById(borrowBook.getBookId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + borrowBook.getBookId() + " introuvable."));

        book.returnBook();
        booksRepository.save(book);

        Date currentDate = new Date();
        borrowBook.setReturnDate(currentDate);
        Borrow rendu = borrowRepository.save(borrowBook);

        // L'exemplaire revenu est propose au premier reservataire. Sans cet
        // appel, le statut DISPONIBLE n'etait jamais atteint et une reservation
        // restait EN_ATTENTE meme une fois le livre revenu en rayon.
        reservationService.signalerRetour(book.getBookId());

        return rendu;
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
    public List<Borrow> booksBorrowedByUser(@PathVariable Integer id) {
        appelant.exigerDAgirPour(id);
        return borrowRepository.findByUserId(id);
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
    public List<Borrow> bookBorrowHistory(@PathVariable Integer id) {
        // L'historique d'un livre nomme tous ses emprunteurs successifs.
        appelant.exigerLeRoleAdmin();
        return borrowRepository.findByBookId(id);
    }


//    @Autowired
//    private EntityManager entityManager;
//
//    @PostMapping
//    public Borrow borrowBook(@RequestBody Borrow borrow) {
//        borrowRepository.save(borrow);
//        Books book = booksRepository.findById(borrow.getBOOKID()).orElseThrow(() -> new NotFoundException("Book not found."));
//        if(book.getNoOfCopies()-1 < 0) {
//            throw new IllegalStateException("There are no available books.");
//        }
//        book.borrowBook();
//        booksRepository.save(book);
//
//        return borrow;
//    }
//
//    @GetMapping
//    public List<Borrow> getAllBorrow() {
//        return borrowRepository.findAll();
//    }
//
//    @PutMapping
//    public Borrow returnBook(@RequestBody Borrow borrow) {
//        borrowRepository.save(borrow);
//        Books book = booksRepository.findById(borrow.getBOOKID()).orElseThrow(() -> new NotFoundException("Book not found."));
//        book.returnBook();
//        booksRepository.save(book);
//
//        Date currentDate = new Date(new java.util.Date().getTime());
//        borrow.setReturnDate(currentDate);
//        return borrow;
//    }
//
//    @GetMapping("user/{id}")
//    public List<Books> booksBorrowedByUser(@PathVariable Integer id) {
//        Query q = entityManager.createNativeQuery("SELECT * FROM BOOKS AS B, BORROW AS L WHERE B.book_id = L.BOOKID AND L.USERID = " + id);
//        List<Books> borrowedBooks = q.getResultList();
//        return borrowedBooks;
//    }
//
//    @GetMapping("book/{id}")
//    public List<Users> bookBorrowHistory(@PathVariable Integer id) {
//        Query q = entityManager.createNativeQuery("SELECT * FROM USERS AS U, BORROW AS L WHERE U.user_id = L.USERID AND L.BOOKID = " + id);
//        List<Users> usersList = q.getResultList();
//        return usersList;
//    }

//    @PostMapping
//    public Borrow borrowBook(@RequestBody Borrow borrow) {
//        borrow(borrow.getBorrowId(), borrow.getUser().getUserId(), borrow.getBook().getBookId());
//        return borrow;
//    }
//
//    @GetMapping
//    public List<Borrow> getAllBorrow() {
//        return borrowRepository.findAll();
//    }
//
//    @PutMapping
//    public Borrow returnBook(@RequestBody Borrow borrow) {
//        Books book = booksRepository.findById(borrow.getBook().getBookId()).orElseThrow(() -> new NotFoundException("Book not found."));
//        book.returnBook();
//        booksRepository.save(book);
//
//        Date currentDate = new Date(new java.util.Date().getTime());
//        borrow.setReturnDate(currentDate);
//        return borrowRepository.save(borrow);
//    }
//
//    @GetMapping("user/{id}")
//    public List<Books> booksBorrowedByUser(@PathVariable Integer id) {
//        Users user = usersRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found."));
//        return user.getBooks();
//    }
//
//    @GetMapping("book/{id}")
//    public List<Users> bookBorrowHistory(@PathVariable Integer id) {
//        Books book = booksRepository.findById(id).orElseThrow(() -> new NotFoundException("Book not found."));
//        return book.getUsers();
//    }
//
//    public void borrow(Integer borrowId, Integer userId, Integer bookId) {
//        Users user = usersRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
//        if(user.getBooks().stream().anyMatch(book -> Objects.equals(book.getBookId(), bookId))) {
//            throw new IllegalStateException("User already borrowed the book");
//        }
//
//        Books book = booksRepository.findById(bookId).orElseThrow(() -> new NotFoundException("Book not found."));
//        if(book.getNoOfCopies()-1 < 0) {
//            throw new IllegalStateException("There are no available books.");
//        }
//
//        book.getUsers().add(user);
//        book.setNoOfCopies(book.getNoOfCopies()-1);
//        booksRepository.save(book);
//
//        user.getBooks().add(book);
//        usersRepository.save(user);
//    }

}
