package com.ibizabroker.bibliotheque.controller;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.service.JwtService;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test d'integration sur GET /api/reservations (endpoint securise).
 *
 * Verifie :
 *  - sans token -> 401 (RS-01)
 *  - avec un token ADHERENT -> 200
 *  - avec un token ADHERENT, tentative de consulter la reservation d'un autre -> 403 (RS-03)
 *
 * Aucune base MySQL n'est requise : le profil "test" bascule sur une base H2 en memoire
 * (voir src/test/resources/application-test.properties).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
 class ReservationSecurityIT {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private JwtService jwtService;

    private String tokenAdherent1;
    private Reservation reservationDeAdherent2;

    @BeforeEach
    void setUp() {
        Users adherent1 = creerAdherent("alice");
        Users adherent2 = creerAdherent("bob");

        Books livre = new Books();
        livre.setBookName("1984");
        livre.setBookAuthor("George Orwell");
        livre.setNoOfCopies(0);
        livre = booksRepository.save(livre);

        // Une reservation qui appartient a bob (adherent2), pas a alice (adherent1).
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent2);
        reservation.setDateReservation(new Date());
        reservation.setDateExpiration(new Date());
        reservation.setStatut(ReservationEnum.EN_ATTENTE);
        reservationDeAdherent2 = reservationRepository.save(reservation);

        UserDetails userDetailsAlice = jwtService.loadUserByUsername("alice");
        tokenAdherent1 = jwtUtil.generateToken(userDetailsAlice);
    }

    private Users creerAdherent(String username) {
        Role roleAdherent = new Role();
        roleAdherent.setRoleName("ADHERENT");
        Set<Role> roles = new HashSet<>(Collections.singletonList(roleAdherent));

        Users user = new Users();
        user.setUsername(username);
        user.setName(username);
        // Le mot de passe n'est pas utilise ici : le token est genere directement
        // via JwtUtil, sans passer par /authenticate.
        user.setPassword("password");
        user.setRole(roles);
        return usersRepository.save(user);
    }

    @Test
    void sansToken_getReservations_retourne401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void avecTokenAdherent_getReservations_retourne200() throws Exception {
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer " + tokenAdherent1))
                .andExpect(status().isOk());
    }

    @Test
    void avecTokenAdherent_consulterReservationDunAutreAdherent_retourne403() throws Exception {
        mockMvc.perform(get("/api/reservations/" + reservationDeAdherent2.getId())
                        .header("Authorization", "Bearer " + tokenAdherent1))
                .andExpect(status().isForbidden());
    }
}
