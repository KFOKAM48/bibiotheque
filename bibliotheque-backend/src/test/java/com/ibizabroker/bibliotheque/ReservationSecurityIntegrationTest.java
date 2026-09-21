package com.ibizabroker.bibliotheque;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.service.JwtService;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test d'intégration de la sécurité du module Réservation (Séance 4).
 *
 * Utilise le profil "test" : base H2 en mémoire (MODE=PostgreSQL), donc
 * `mvn test` fonctionne directement sur l'hôte sans Docker.
 * Chaque méthode est transactionnelle : les données créées sont annulées à la fin.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sansToken_getReservations_renvoie_401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adherentAuthentifie_getReservations_renvoie_200_avec_ses_seules_reservations() throws Exception {
        Set<Users> adhs = seed("adherent1", "adherent2");
        Users adherent1 = userNamed(adhs, "adherent1");
        Users adherent2 = userNamed(adhs, "adherent2");
        Books livre = creerLivre("Livre Partage");
        creerReservation(adherent1, livre);
        creerReservation(adherent2, livre);

        String token = tokenPour("adherent1");

        mockMvc.perform(get("/api/reservations").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(mvcResult -> {
                    JsonNode json = objectMapper.readTree(mvcResult.getResponse().getContentAsString());
                    if (!(json.isArray() && json.size() == 1)) {
                        throw new AssertionError("L'ADHERENT 1 ne devait recevoir que sa réservation, reçu: " + json);
                    }
                });
    }

    @Test
    void adherent_accedant_a_la_reservation_dun_autre_recoit_403() throws Exception {
        Set<Users> adhs = seed("adherent1", "adherent2");
        Users adherent1 = userNamed(adhs, "adherent1");
        Users adherent2 = userNamed(adhs, "adherent2");
        Books livre = creerLivre("Livre Partage");
        Reservation resaAdherent2 = creerReservation(adherent2, livre);
        creerReservation(adherent1, livre);

        String token = tokenPour("adherent1");

        mockMvc.perform(get("/api/reservations/" + resaAdherent2.getReservationId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adherent_tentant_supprimer_une_reservation_recoit_403() throws Exception {
        Set<Users> adhs = seed("adherent1", "adherent2");
        Users adherent1 = userNamed(adhs, "adherent1");
        Books livre = creerLivre("Livre Partage");
        Reservation resa = creerReservation(adherent1, livre);

        String token = tokenPour("adherent1");

        mockMvc.perform(delete("/api/reservations/" + resa.getReservationId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void bibliothecaire_authentifie_getReservations_voit_toutes_les_reservations() throws Exception {
        Set<Users> adhs = seed("adherent1", "adherent2");
        Users adherent1 = userNamed(adhs, "adherent1");
        Users adherent2 = userNamed(adhs, "adherent2");
        Books livre = creerLivre("Livre Partage");
        creerReservation(adherent1, livre);
        creerReservation(adherent2, livre);

        String token = tokenPour("bibliothecaire");

        mockMvc.perform(get("/api/reservations").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(mvcResult -> {
                    JsonNode json = objectMapper.readTree(mvcResult.getResponse().getContentAsString());
                    if (!(json.isArray() && json.size() == 2)) {
                        throw new AssertionError("Le bibliothécaire doit voir les 2 réservations, reçu: " + json);
                    }
                });
    }

    @Test
    void adherent_creant_une_reservation_au_nom_dun_autre_garde_son_identite() throws Exception {
        Set<Users> adhs = seed("adherent1", "adherent2");
        Users adherent1 = userNamed(adhs, "adherent1");
        Users adherent2 = userNamed(adhs, "adherent2");
        Books livre = creerLivre("Livre Indisponible");

        String token = tokenPour("adherent1");

        mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"livreId\": " + livre.getBookId() + ", \"adherentId\": " + adherent2.getUserId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.adherentId").value(adherent1.getUserId()));
    }

    private Set<Users> seed(String u1, String u2) {
        Role roleAdherent = roleRepository.save(role("ADHERENT"));
        Role roleBiblio = roleRepository.save(role("BIBLIOTHECAIRE"));

        Users adherent1 = creerUser(u1, "Adherent Un", roleAdherent);
        Users adherent2 = creerUser(u2, "Adherent Deux", roleAdherent);
        creerUser("bibliothecaire", "Bibliothecaire", roleBiblio);

        Set<Users> adherents = new HashSet<>();
        adherents.add(adherent1);
        adherents.add(adherent2);
        return adherents;
    }

    private Role role(String nom) {
        Role role = new Role();
        role.setRoleName(nom);
        return role;
    }

    private Users creerUser(String username, String name, Role role) {
        Users user = new Users();
        user.setUsername(username);
        user.setName(name);
        user.setPassword(passwordEncoder.encode("pass123"));
        Set<Role> roles = new HashSet<>();
        roles.add(role);
        user.setRole(roles);
        return usersRepository.save(user);
    }

    private Users userNamed(Set<Users> users, String username) {
        return users.stream()
                .filter(u -> username.equals(u.getUsername()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Utilisateur " + username + " non cree"));
    }

    private Books creerLivre(String nom) {
        Books livre = new Books();
        livre.setBookName(nom);
        livre.setBookAuthor("Auteur Test");
        livre.setBookGenre("Roman");
        livre.setNoOfCopies(0);
        return booksRepository.save(livre);
    }

    private Reservation creerReservation(Users adherent, Books livre) {
        Reservation reservation = new Reservation();
        reservation.setAdherent(adherent);
        reservation.setLivre(livre);
        reservation.setStatut(ReservationStatut.EN_ATTENTE);
        reservation.setDateReservation(new Date());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 7);
        reservation.setDateExpiration(cal.getTime());
        return reservationRepository.save(reservation);
    }

    private String tokenPour(String username) {
        return jwtUtil.generateToken(jwtService.loadUserByUsername(username));
    }
}
