package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class ReservationControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Users adherent1;
    private Users adherent2;
    private Reservation reservationAdherent1;
    private String tokenAdherent1;
    private String tokenAdherent2;

    @BeforeEach
    public void setUp() {
        // Nettoyer la base
        reservationRepository.deleteAll();
        usersRepository.deleteAll();

        // ⭐ Récupérer ou créer le rôle ADHERENT correctement
        Role roleAdherent = roleRepository.findByRoleName("ADHERENT")
                .orElseGet(() -> {
                    Role r = new Role();
                    r.setRoleName("ADHERENT");
                    return roleRepository.saveAndFlush(r);  // ⭐ saveAndFlush
                });

        // Créer A1
        adherent1 = new Users();
        adherent1.setUsername("test_adherent1");
        adherent1.setName("Adhérent 1");
        adherent1.setPassword(passwordEncoder.encode("password"));
        adherent1.setRole(new HashSet<>(Collections.singletonList(roleAdherent)));
        adherent1 = usersRepository.saveAndFlush(adherent1);  // ⭐ saveAndFlush

        // Créer A2
        adherent2 = new Users();
        adherent2.setUsername("test_adherent2");
        adherent2.setName("Adhérent 2");
        adherent2.setPassword(passwordEncoder.encode("password"));
        adherent2.setRole(new HashSet<>(Collections.singletonList(roleAdherent)));
        adherent2 = usersRepository.saveAndFlush(adherent2);  // ⭐ saveAndFlush

        // Créer un livre
        Books livre = new Books();
        livre.setBookName("L1");
        livre.setBookAuthor("Auteur");
        livre.setBookGenre("Roman");
        livre.setNoOfCopies(0);
        livre = booksRepository.saveAndFlush(livre);  // ⭐ saveAndFlush

        // Créer une réservation pour A1
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent1);
        reservation.setDateReservation(new Date());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 7);
        reservation.setDateExpiration(cal.getTime());
        reservation.setStatut(ReservationStatus.EN_ATTENTE);
        reservationAdherent1 = reservationRepository.saveAndFlush(reservation);  // ⭐ saveAndFlush
    }

    // ============================================
    // TEST : Sans token → 401
    // ============================================

    @Test
    public void sansToken_getReservations_renvoie401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    // ============================================
    // TEST : Avec token ADHERENT → 200
    // ============================================

    @Test
    public void avecTokenAdherent_getReservations_renvoie200() throws Exception {
        // Récupérer un token pour A1
        String token = obtenirToken("test_adherent1", "password");

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    // ============================================
    // TEST : Avec token ADHERENT sur la réservation d'un autre → 403
    // ============================================

    @Test
    public void avecTokenAdherent_getReservationDunAutre_renvoie403() throws Exception {
        // Récupérer un token pour A2
        String token = obtenirToken("test_adherent2", "password");

        // A2 essaie de voir la réservation de A1
        mockMvc.perform(get("/api/reservations/" + reservationAdherent1.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    // ============================================
    // MÉTHODE UTILITAIRE POUR OBTENIR UN TOKEN
    // ============================================

    private String obtenirToken(String username, String password) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";

        String response = mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/authenticate")
                                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                                .content(body))
                .andReturn().getResponse().getContentAsString();

        // ⭐ Le backend retourne "jwtToken" (pas "token")
        int start = response.indexOf("\"jwtToken\":\"") + 12;
        int end = response.indexOf("\"", start);
        return response.substring(start, end);
    }
}