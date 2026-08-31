package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.BorrowRequest;
import com.ibizabroker.bibliotheque.dto.BorrowResponse;
import com.ibizabroker.bibliotheque.dto.ReturnRequest;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Emprunts et retours.
 *
 * <p>Chaque operation touche deux tables — {@code borrow} et le stock de
 * {@code books} — et doit donc etre atomique : une decrementation enregistree
 * sans son emprunt ferait disparaitre un exemplaire du catalogue sans que
 * personne ne le detienne. Les methodes d'ecriture portent {@code @Transactional}
 * pour cette raison ; le controleur, ou vivait auparavant toute cette logique,
 * n'en avait aucune.
 */
@Service
public class BorrowService {

    /** Duree d'un emprunt, en jours. */
    private static final int DUREE_EMPRUNT_JOURS = 7;

    private final BorrowRepository borrowRepository;
    private final UsersRepository usersRepository;
    private final BooksRepository booksRepository;
    private final ReservationService reservationService;

    public BorrowService(BorrowRepository borrowRepository,
                         UsersRepository usersRepository,
                         BooksRepository booksRepository,
                         ReservationService reservationService) {
        this.borrowRepository = borrowRepository;
        this.usersRepository = usersRepository;
        this.booksRepository = booksRepository;
        this.reservationService = reservationService;
    }

    /**
     * Enregistre un emprunt.
     *
     * <p>Trois refus possibles, tous en 409 : plus aucun exemplaire, tous les
     * exemplaires restants promis a d'autres reservataires (RG-07), ou un
     * exemplaire de ce meme livre deja detenu par l'adherent.
     */
    @Transactional
    public BorrowResponse emprunter(BorrowRequest demande) {
        Integer userId = demande == null ? null : demande.getUserId();
        Integer bookId = demande == null ? null : demande.getBookId();

        if (userId == null) {
            throw new IllegalArgumentException("Le champ userId est obligatoire.");
        }
        if (bookId == null) {
            throw new IllegalArgumentException("Le champ bookId est obligatoire.");
        }

        Users adherent = usersRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Utilisateur avec l'id " + userId + " introuvable."));

        Books livre = booksRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + bookId + " introuvable."));

        // Rupture de stock : un refus, donc un 409. C'etait auparavant un 200
        // accompagne d'une phrase en anglais, alors qu'aucun emprunt n'etait
        // enregistre — tout client se fiant au code HTTP croyait l'operation
        // reussie. Le test noOfCopies == null couvre les livres crees sans
        // nombre d'exemplaires, que POST /admin/books acceptait autrefois.
        int exemplaires = livre.getNoOfCopies() == null ? 0 : livre.getNoOfCopies();
        if (exemplaires < 1) {
            throw new BusinessRuleException("Le livre \"" + livre.getBookName()
                    + "\" n'a plus d'exemplaire disponible.");
        }

        // RG-07 : les exemplaires deja promis a un reservataire sont mis de cote.
        long promisAAutrui = reservationService.compterExemplairesPromisAAutrui(bookId, userId);
        if (exemplaires - promisAAutrui < 1) {
            throw new BusinessRuleException("RG-07 : le ou les exemplaires disponibles de \""
                    + livre.getBookName() + "\" sont reserves par un autre adherent.");
        }

        livre.borrowBook();
        booksRepository.save(livre);

        Date maintenant = new Date();
        Calendar echeance = Calendar.getInstance();
        echeance.setTime(maintenant);
        echeance.add(Calendar.DATE, DUREE_EMPRUNT_JOURS);

        Borrow emprunt = new Borrow();
        emprunt.setUserId(userId);
        emprunt.setBookId(bookId);
        emprunt.setIssueDate(maintenant);
        emprunt.setDueDate(echeance.getTime());
        emprunt.setReturnDate(null);

        Borrow enregistre = borrowRepository.save(emprunt);

        // L'adherent tient le livre : sa reservation est satisfaite et libere sa
        // place du quota RG-03.
        reservationService.honorerLaReservation(bookId, userId);

        return BorrowResponse.de(enregistre, livre.getBookName(), adherent.getName());
    }

    /**
     * Clot un emprunt et remet l'exemplaire en stock.
     *
     * <p>Un emprunt deja rendu est refuse en 409. Sans ce controle, rejouer la
     * requete incrementait le stock une seconde fois : le catalogue finissait par
     * annoncer plus d'exemplaires que la bibliotheque n'en possede, et un simple
     * rechargement de page suffisait a le provoquer.
     */
    @Transactional
    public BorrowResponse rendre(ReturnRequest demande) {
        Integer borrowId = demande == null ? null : demande.getBorrowId();
        if (borrowId == null) {
            throw new IllegalArgumentException("Le champ borrowId est obligatoire.");
        }

        Borrow emprunt = borrowRepository.findById(borrowId)
                .orElseThrow(() -> new NotFoundException(
                        "Emprunt avec l'id " + borrowId + " introuvable."));

        if (emprunt.getReturnDate() != null) {
            throw new BusinessRuleException("L'emprunt " + borrowId + " a deja ete rendu.");
        }

        Books livre = booksRepository.findById(emprunt.getBookId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + emprunt.getBookId() + " introuvable."));

        livre.returnBook();
        booksRepository.save(livre);

        emprunt.setReturnDate(new Date());
        Borrow rendu = borrowRepository.save(emprunt);

        // L'exemplaire revenu est propose au premier reservataire. Sans cet
        // appel, le statut DISPONIBLE n'etait jamais atteint et une reservation
        // restait EN_ATTENTE meme une fois le livre revenu en rayon.
        reservationService.signalerRetour(livre.getBookId());

        String nomAdherent = usersRepository.findById(emprunt.getUserId())
                .map(Users::getName)
                .orElse(null);
        return BorrowResponse.de(rendu, livre.getBookName(), nomAdherent);
    }

    /**
     * Adherent detenteur d'un emprunt, ou {@code null} si l'emprunt n'existe pas.
     *
     * <p>Sert au controleur a savoir a qui appartient l'emprunt avant d'appliquer
     * la regle d'habilitation. L'absence est rendue par {@code null} et non par
     * une exception : un identifiant inconnu doit ressortir en 404 depuis
     * {@link #rendre}, pas en 403 depuis le controle d'acces.
     */
    @Transactional(readOnly = true)
    public Integer detenteur(Integer borrowId) {
        return borrowRepository.findById(borrowId).map(Borrow::getUserId).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<BorrowResponse> listerTout() {
        return enrichir(borrowRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<BorrowResponse> listerParAdherent(Integer userId) {
        return enrichir(borrowRepository.findByUserId(userId));
    }

    @Transactional(readOnly = true)
    public List<BorrowResponse> listerParLivre(Integer bookId) {
        return enrichir(borrowRepository.findByBookId(bookId));
    }

    /**
     * Complete une liste d'emprunts avec le titre du livre et le nom de
     * l'adherent.
     *
     * <p>Les libelles sont charges en deux requetes groupees, pas une par ligne :
     * l'historique complet de la bibliotheque se lit en trois requetes quelle que
     * soit sa taille.
     */
    private List<BorrowResponse> enrichir(List<Borrow> emprunts) {
        Map<Integer, String> titres = titresDesLivres(identifiants(emprunts, Borrow::getBookId));
        Map<Integer, String> noms = nomsDesAdherents(identifiants(emprunts, Borrow::getUserId));

        return emprunts.stream()
                .map(emprunt -> BorrowResponse.de(emprunt,
                        titres.get(emprunt.getBookId()),
                        noms.get(emprunt.getUserId())))
                .toList();
    }

    private Set<Integer> identifiants(List<Borrow> emprunts, Function<Borrow, Integer> extracteur) {
        return emprunts.stream()
                .map(extracteur)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private Map<Integer, String> titresDesLivres(Collection<Integer> bookIds) {
        if (bookIds.isEmpty()) {
            return Map.of();
        }
        return booksRepository.findAllById(bookIds).stream()
                .filter(livre -> livre.getBookName() != null)
                .collect(Collectors.toMap(Books::getBookId, Books::getBookName));
    }

    private Map<Integer, String> nomsDesAdherents(Collection<Integer> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return usersRepository.findAllById(userIds).stream()
                .filter(compte -> compte.getName() != null)
                .collect(Collectors.toMap(Users::getUserId, Users::getName));
    }
}
