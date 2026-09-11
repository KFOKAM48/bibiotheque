package com.ibizabroker.bibliotheque.testdata;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.enums.StatutReservation;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;

/**
 * Poser les données et émettre de vrais tokens pour les tests d'intégration.
 * Les écritures passent par un TransactionTemplate explicite : le test
 * MockMvc n'est pas transactionnel, les entités doivent être détachées
 * avec leurs relations déjà initialisées.
 */
@Component
public class TestAuthHelper {

    public static final String MOT_DE_PASSE = "motdepasse123";

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TransactionTemplate transactionTemplate;

    /**
     * Idempotent : la base H2 survit entre les tests d'un même contexte
     * (DB_CLOSE_DELAY=-1), repartir de l'utilisateur existant évite les
     * doublons de username — même logique que le seed conditionnel.
     */
    public Users creerAdherent(String username, String name) {
        return transactionTemplate.execute(status -> {
            Optional<Users> existant = usersRepository.findByUsername(username);
            if (existant.isPresent()) {
                return existant.get();
            }

            // La base de test part vide : le rôle User est créé à la première
            // demande, même logique que le seed conditionnel de production.
            Role roleUser = roleRepository.findByRoleName("User")
                    .orElseGet(() -> {
                        Role nouveau = new Role();
                        nouveau.setRoleName("User");
                        return roleRepository.save(nouveau);
                    });

            Users user = new Users();
            user.setUsername(username);
            user.setName(name);
            user.setPassword(passwordEncoder.encode(MOT_DE_PASSE));
            user.setRole(new HashSet<>());
            user.getRole().add(roleUser);
            return usersRepository.save(user);
        });
    }

    public Integer creerReservation(Users adherent) {
        return transactionTemplate.execute(status -> {
            Books livre = new Books();
            livre.setBookName("Livre emprunté");
            livre.setBookAuthor("Auteur");
            livre.setBookGenre("Roman");
            livre.setNoOfCopies(0);
            livre = booksRepository.save(livre);

            Reservation reservation = new Reservation();
            reservation.setLivre(livre);
            reservation.setAdherent(adherent);
            reservation.setDateReservation(LocalDateTime.now());
            reservation.setDateExpiration(LocalDateTime.now().plusDays(7));
            reservation.setStatut(StatutReservation.EN_ATTENTE);
            return reservationRepository.save(reservation).getReservationId();
        });
    }

    /**
     * Émet un vrai JWT signé par le JwtUtil de production, après
     * authentification réelle par l'AuthenticationManager.
     */
    public String emettreToken(String username, AuthenticationManager authenticationManager) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, MOT_DE_PASSE));
        return jwtUtil.generateToken(
                (org.springframework.security.core.userdetails.User) authentication.getPrincipal());
    }
}
