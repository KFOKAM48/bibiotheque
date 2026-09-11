package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dto.BookRequest;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Catalogue : consultation, ecriture et retrait d'un livre. */
@Service
public class BookService {

    /** Statuts qui font qu'une reservation compte encore. */
    private static final List<ReservationStatut> STATUTS_ACTIFS =
            List.of(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);

    private final BooksRepository booksRepository;
    private final ReservationRepository reservationRepository;
    private final BorrowRepository borrowRepository;

    public BookService(BooksRepository booksRepository,
                       ReservationRepository reservationRepository,
                       BorrowRepository borrowRepository) {
        this.booksRepository = booksRepository;
        this.reservationRepository = reservationRepository;
        this.borrowRepository = borrowRepository;
    }

    @Transactional(readOnly = true)
    public List<Books> listerLeCatalogue() {
        return booksRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Books consulter(Integer id) {
        return exigerLeLivre(id);
    }

    @Transactional
    public Books creer(BookRequest demande) {
        Books livre = new Books();
        appliquer(demande, livre);
        return booksRepository.save(livre);
    }

    @Transactional
    public Books modifier(Integer id, BookRequest demande) {
        Books livre = exigerLeLivre(id);
        appliquer(demande, livre);
        return booksRepository.save(livre);
    }

    /**
     * Retire un livre du catalogue.
     *
     * <p>Deux situations bloquent, et pour deux raisons distinctes.
     *
     * <p>Une <b>reservation active</b> — EN_ATTENTE ou DISPONIBLE — est une
     * promesse faite a un adherent : supprimer le livre la ferait disparaitre
     * sans que personne ne soit prevenu. Une <b>emprunt en cours</b> est un
     * exemplaire reellement sorti : le retirer du catalogue reviendrait a perdre
     * la trace de qui le detient.
     *
     * <p>L'historique, lui, ne bloque pas mais part avec le livre : emprunts clos
     * et reservations soldees pointent vers lui par cle etrangere (migration V4),
     * et les conserver rendrait la suppression impossible. Bloquer sur eux
     * rendrait a l'inverse indelebile tout livre ayant un jour ete emprunte.
     */
    @Transactional
    public void supprimer(Integer id) {
        Books livre = exigerLeLivre(id);

        List<Reservation> reservations = reservationRepository.findByLivreBookId(id);
        long reservationsActives = reservations.stream()
                .filter(reservation -> STATUTS_ACTIFS.contains(reservation.getStatut()))
                .count();
        if (reservationsActives > 0) {
            throw new BusinessRuleException("Le livre \"" + livre.getBookName() + "\" porte encore "
                    + reservationsActives + " reservation(s) active(s) : annulez-les ou supprimez-les"
                    + " avant de le retirer du catalogue.");
        }

        List<Borrow> emprunts = borrowRepository.findByBookId(id);
        long empruntsEnCours = emprunts.stream()
                .filter(emprunt -> emprunt.getReturnDate() == null)
                .count();
        if (empruntsEnCours > 0) {
            throw new BusinessRuleException("Le livre \"" + livre.getBookName() + "\" fait l'objet de "
                    + empruntsEnCours + " emprunt(s) en cours : attendez leur retour avant de le retirer"
                    + " du catalogue.");
        }

        if (!reservations.isEmpty()) {
            reservationRepository.deleteAll(reservations);
        }
        if (!emprunts.isEmpty()) {
            borrowRepository.deleteAll(emprunts);
        }
        booksRepository.delete(livre);
    }

    private void appliquer(BookRequest demande, Books livre) {
        livre.setBookName(demande.getBookName());
        livre.setBookAuthor(demande.getBookAuthor());
        livre.setBookGenre(demande.getBookGenre());
        livre.setNoOfCopies(demande.getNoOfCopies());
    }

    private Books exigerLeLivre(Integer id) {
        return booksRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Book with id " + id + " does not exist."));
    }
}
