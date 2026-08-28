package com.ibizabroker.bibliotheque.seed;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Seed automatique de la base de données pour l'évaluation.
 *
 * S'exécute au démarrage de Spring Boot.
 * Idempotent : réexécuter ne crée pas de doublons.
 *
 * Scénario :
 *   Admin  (admin) → rôle Admin
 *   A1 (Adherent 1) → rôle User, 1 réservation active
 *   A2 (Adherent 2) → rôle User, 3 réservations actives
 *   A3 (Adherent 3) → rôle User, 4 emprunts actifs (L2-L5)
 *   L1 Python Crash Course → noOfCopies=0 (indisponible, réservable)
 *   L2 Une brève histoire du temps → noOfCopies=0
 *   L3 Harry Potter à l'école des sorciers → noOfCopies=0
 *   L4 Clean Code → noOfCopies=0
 *   L5 Effective Java → noOfCopies=0
 */
@Component
public class DatabaseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    @Autowired private UsersRepository usersRepository;
    @Autowired private BooksRepository booksRepository;
    @Autowired private BorrowRepository borrowRepository;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Role adminRole;
    private Role userRole;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("========================================");
        log.info("  SEED : Initialisation de la base");
        log.info("========================================");

        // 1. Rôles
        adminRole = findOrCreateRole("Admin");
        userRole  = findOrCreateRole("User");

        // 2. Utilisateurs
        Users admin = seedAdmin();
        Users a1 = seedAdherent("A1", "Adherent 1", "A1Password123");
        Users a2 = seedAdherent("A2", "Adherent 2", "A2Password123");
        Users a3 = seedAdherent("A3", "Adherent 3", "A3Password123");

        // 3. Livres (tous noOfCopies=0 pour correspondre au scénario)
        Books l1 = seedBook("Python Crash Course",
                "Eric Matthes", "Informatique / Programmation", 0);
        Books l2 = seedBook("Une brève histoire du temps",
                "Stephen Hawking", "Science / Vulgarisation", 0);
        Books l3 = seedBook("Harry Potter à l'école des sorciers",
                "J.K. Rowling", "Fantasy / Jeunesse", 0);
        Books l4 = seedBook("Clean Code",
                "Robert C. Martin", "Informatique", 0);
        Books l5 = seedBook("Effective Java",
                "Joshua Bloch", "Informatique / Programmation", 0);

        // 4. Emprunts actifs pour A3 (L2, L3, L4, L5) — non rendus
        seedBorrow(a3, l2);
        seedBorrow(a3, l3);
        seedBorrow(a3, l4);
        seedBorrow(a3, l5);

        // 5. Réservations actives
        //    A1 : 1 réservation active (L5)
        seedReservation(a1, l5);
        //    A2 : 3 réservations actives (L2, L3, L4) — MAX = 3
        seedReservation(a2, l2);
        seedReservation(a2, l3);
        seedReservation(a2, l4);

        log.info("========================================");
        log.info("  SEED : Terminé avec succès");
        log.info("========================================");
        printSummary();
    }

    // ----------------------------------------------------------------
    //  RÔLES
    // ----------------------------------------------------------------

    private Role findOrCreateRole(String roleName) {
        Optional<Role> existing = roleRepository.findByRoleName(roleName);
        if (existing.isPresent()) {
            log.info("  Rôle '{}' existant (id={})", roleName, existing.get().getRoleId());
            return existing.get();
        }
        Role role = new Role();
        role.setRoleName(roleName);
        Role saved = roleRepository.save(role);
        log.info("  Rôle '{}' créé (id={})", roleName, saved.getRoleId());
        return saved;
    }

    // ----------------------------------------------------------------
    //  ADMIN
    // ----------------------------------------------------------------

    private Users seedAdmin() {
        Optional<Users> existing = usersRepository.findByUsername("admin");
        Users admin;
        if (existing.isPresent()) {
            admin = existing.get();
            log.info("  Admin existant userId={}", admin.getUserId());
        } else {
            admin = new Users();
            admin.setUsername("admin");
            admin.setName("Administrateur");
            log.info("  Création admin");
        }
        admin.setPassword(passwordEncoder.encode("admin123"));
        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);
        admin.setRole(roles);
        Users saved = usersRepository.save(admin);
        log.info("  Admin sauvegardé userId={}", saved.getUserId());
        return saved;
    }

    // ----------------------------------------------------------------
    //  ADHÉRENTS
    // ----------------------------------------------------------------

    private Users seedAdherent(String username, String name, String rawPassword) {
        Optional<Users> existing = usersRepository.findByUsername(username);
        Users user;
        if (existing.isPresent()) {
            user = existing.get();
            log.info("  {} existant userId={}", username, user.getUserId());
        } else {
            user = new Users();
            user.setUsername(username);
            user.setName(name);
            log.info("  Création {}", username);
        }
        user.setPassword(passwordEncoder.encode(rawPassword));
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRole(roles);
        Users saved = usersRepository.save(user);
        log.info("  {} sauvegardé userId={}", username, saved.getUserId());
        return saved;
    }

    // ----------------------------------------------------------------
    //  LIVRES
    // ----------------------------------------------------------------

    /**
     * Idempotent : cherche par nom, met à jour noOfCopies si existant.
     */
    private Books seedBook(String name, String author, String genre, int noOfCopies) {
        List<Books> all = booksRepository.findAll();
        Optional<Books> existing = all.stream()
                .filter(b -> name.equals(b.getBookName()))
                .findFirst();

        Books book;
        if (existing.isPresent()) {
            book = existing.get();
            log.info("  Livre '{}' existant bookId={}", name, book.getBookId());
        } else {
            book = new Books();
            book.setBookName(name);
            log.info("  Création livre '{}'", name);
        }
        book.setBookAuthor(author);
        book.setBookGenre(genre);
        book.setNoOfCopies(noOfCopies);

        Books saved = booksRepository.save(book);
        log.info("  Livre '{}' bookId={} noOfCopies={}",
                name, saved.getBookId(), saved.getNoOfCopies());
        return saved;
    }

    // ----------------------------------------------------------------
    //  EMPRUNTS
    // ----------------------------------------------------------------

    /**
     * Crée un emprunt actif (returnDate=null).
     * Idempotent : vérifie qu'aucun emprunt actif n'existe déjà.
     */
    private void seedBorrow(Users user, Books book) {
        List<Borrow> existing = borrowRepository.findByUserId(user.getUserId());
        boolean already = existing.stream()
                .anyMatch(b -> b.getBookId().equals(book.getBookId())
                        && b.getReturnDate() == null);
        if (already) {
            log.info("  Emprunt {}->{} déjà actif (skip)",
                    user.getUsername(), book.getBookName());
            return;
        }

        Borrow borrow = new Borrow();
        borrow.setUserId(user.getUserId());
        borrow.setBookId(book.getBookId());

        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        cal.add(Calendar.DAY_OF_MONTH, 7);

        borrow.setIssueDate(now);
        borrow.setDueDate(cal.getTime());
        borrow.setReturnDate(null);

        borrowRepository.save(borrow);
        log.info("  Emprunt créé : {} -> {} (non rendu)",
                user.getUsername(), book.getBookName());
    }

    // ----------------------------------------------------------------
    //  RÉSERVATIONS
    // ----------------------------------------------------------------

    /**
     * Crée une réservation active EN_ATTENTE.
     * Vérifie RG-01 (noOfCopies==0) et RG-02 (pas de doublon actif).
     * Idempotent.
     */
    private void seedReservation(Users user, Books book) {
        // RG-01
        if (book.getNoOfCopies() > 0) {
            log.warn("  RG-01: {} est encore dispo (noOfCopies={}), réservation ignorée",
                    book.getBookName(), book.getNoOfCopies());
            return;
        }

        // RG-02
        List<StatutReservation> statutsActifs = Arrays.asList(
                StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);
        Optional<Reservation> existing = reservationRepository
                .findByAdherentAndLivreAndStatutIn(user, book, statutsActifs);
        if (existing.isPresent()) {
            log.info("  Réservation active {}->{} déjà existante (skip)",
                    user.getUsername(), book.getBookName());
            return;
        }

        // RG-04
        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        cal.add(Calendar.DAY_OF_MONTH, 7);

        Reservation r = new Reservation();
        r.setAdherent(user);
        r.setLivre(book);
        r.setDateReservation(now);
        r.setDateExpiration(cal.getTime());
        r.setStatut(StatutReservation.EN_ATTENTE);

        Reservation saved = reservationRepository.save(r);
        log.info("  Réservation créée id={} : {} -> {} ({})",
                saved.getId(), user.getUsername(), book.getBookName(), saved.getStatut());
    }

    // ----------------------------------------------------------------
    //  RÉSUMÉ
    // ----------------------------------------------------------------

    private void printSummary() {
        log.info("---------- RÉSUMÉ ----------");
        usersRepository.findAll().forEach(u ->
                log.info("USER  : {} (id={}, roles={})", u.getUsername(), u.getUserId(), u.getRole()));
        booksRepository.findAll().forEach(b ->
                log.info("BOOK  : '{}' (id={}, copies={})", b.getBookName(), b.getBookId(), b.getNoOfCopies()));
        borrowRepository.findAll().forEach(b ->
                log.info("BORROW: userId={} bookId={} returnDate={}", b.getUserId(), b.getBookId(), b.getReturnDate()));
        reservationRepository.findAll().forEach(r ->
                log.info("RESA  : userId={} bookId={} statut={}", r.getAdherent().getUserId(), r.getLivre().getBookId(), r.getStatut()));
    }
}
