package com.ibizabroker.bibliotheque.configuration;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.service.ReservationService;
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
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private BorrowRepository borrowRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        createAdminIfMissing();

        Role userRole = findOrCreateRole("User");
        Users a1 = createAdherentIfMissing("A1", "a1", userRole);
        Users a2 = createAdherentIfMissing("A2", "a2", userRole);
        Users a3 = createAdherentIfMissing("A3", "a3", userRole);

        Books l1 = createBookIfMissing("L1", "Auteur L1", "TEST");
        Books l2 = createBookIfMissing("L2", "Auteur L2", "TEST");
        Books l3 = createBookIfMissing("L3", "Auteur L3", "TEST");
        Books l4 = createBookIfMissing("L4", "Auteur L4", "TEST");
        Books l5 = createBookIfMissing("L5", "Auteur L5", "TEST");

        createActiveBorrowIfMissing(a3, l2);
        createActiveBorrowIfMissing(a3, l3);
        createActiveBorrowIfMissing(a3, l4);
        createActiveBorrowIfMissing(a3, l5);

        createActiveReservationIfMissing(a2, l2);
        createActiveReservationIfMissing(a2, l3);
        createActiveReservationIfMissing(a2, l4);

        System.out.println("Jeu de données Réservation initialisé : L1-L5 et A1-A3.");
    }

    private void createAdminIfMissing() {
        if (usersRepository.findByUsername("admin").isPresent()) {
            return;
        }

        Role adminRole = findOrCreateRole("Admin");
        Users admin = new Users();
        admin.setUsername("admin");
        admin.setName("Administrator");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setRole(new HashSet<>(Arrays.asList(adminRole)));
        usersRepository.save(admin);
    }

    private Role findOrCreateRole(String roleName) {
        return usersRepository.findAll().stream()
                .filter(user -> user.getRole() != null)
                .flatMap(user -> user.getRole().stream())
                .filter(role -> roleName.equals(role.getRoleName()))
                .findFirst()
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setRoleName(roleName);
                    return role;
                });
    }

    private Users createAdherentIfMissing(String reference, String password, Role userRole) {
        return usersRepository.findByUsername(reference).orElseGet(() -> {
            Users adherent = new Users();
            adherent.setUsername(reference);
            adherent.setName(reference);
            adherent.setPassword(passwordEncoder.encode(password));
            adherent.setRole(new HashSet<>(Arrays.asList(userRole)));
            return usersRepository.save(adherent);
        });
    }

    private Books createBookIfMissing(String reference, String author, String genre) {
        return booksRepository.findByBookName(reference).orElseGet(() -> {
            Books livre = new Books();
            livre.setBookName(reference);
            livre.setBookAuthor(author);
            livre.setBookGenre(genre);
            livre.setNoOfCopies(1);
            return booksRepository.save(livre);
        });
    }

    private void createActiveBorrowIfMissing(Users adherent, Books livre) {
        if (borrowRepository.existsByUserIdAndBookIdAndReturnDateIsNull(
                adherent.getUserId(), livre.getBookId())) {
            return;
        }

        Date issueDate = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(issueDate);
        calendar.add(Calendar.DATE, 7);

        Borrow borrow = new Borrow();
        borrow.setUserId(adherent.getUserId());
        borrow.setBookId(livre.getBookId());
        borrow.setIssueDate(issueDate);
        borrow.setDueDate(calendar.getTime());
        borrowRepository.save(borrow);

        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            livre.borrowBook();
            booksRepository.save(livre);
        }
    }

    private void createActiveReservationIfMissing(Users adherent, Books livre) {
        List<StatutReservation> statutsActifs = Arrays.asList(
                StatutReservation.EN_ATTENTE,
                StatutReservation.DISPONIBLE
        );
        boolean existe = !reservationRepository
                .findByAdherentUserIdAndLivreBookIdAndStatutIn(
                        adherent.getUserId(),
                        livre.getBookId(),
                        statutsActifs
                )
                .isEmpty();
        if (existe) {
            return;
        }

        ReservationRequest request = new ReservationRequest();
        request.setLivreId(livre.getBookId());
        request.setAdherentId(adherent.getUserId());
        reservationService.createReservation(request);
    }
}
