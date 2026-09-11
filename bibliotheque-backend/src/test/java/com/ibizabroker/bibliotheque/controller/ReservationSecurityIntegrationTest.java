package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ReservationSecurityIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String tokenAdherentA;
    private String tokenAdherentB;
    private Integer reservationIdDeA;

    @BeforeEach
    void setUp() {
        Users adherentA = creerOuRecupererAdherent("secu-adherent-a");
        Users adherentB = creerOuRecupererAdherent("secu-adherent-b");

        Books livre = new Books();
        livre.setBookName("Livre Securite Test");
        livre.setBookAuthor("Auteur Test");
        livre.setBookGenre("Test");
        livre.setNoOfCopies(0);
        livre = booksRepository.save(livre);

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherentA);
        reservation.setDateReservation(new Date());
        reservation.setDateExpiration(new Date());
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation = reservationRepository.save(reservation);
        reservationIdDeA = reservation.getId();

        tokenAdherentA = login("secu-adherent-a");
        tokenAdherentB = login("secu-adherent-b");
    }

    private Users creerOuRecupererAdherent(String username) {
        return usersRepository.findByUsername(username).orElseGet(() -> {
            Role role = new Role();
            role.setRoleName("User");

            Users u = new Users();
            u.setUsername(username);
            u.setName(username);
            u.setPassword(passwordEncoder.encode("password123"));
            u.setRole(Set.of(role));
            return usersRepository.save(u);
        });
    }

    private String login(String username) {
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "password123");
        body.put("name", username);
        body.put("role", List.of(Map.of("roleName", "User")));

        ResponseEntity<Map> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/authenticate", body, Map.class);
        return (String) response.getBody().get("jwtToken");
    }

    @Test
    void sansTokenListeReservationsRenvoie401() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "http://localhost:" + port + "/api/reservations", String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void avecTokenAdherentListeReservationsRenvoie200() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(tokenAdherentA);

        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/reservations",
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void unAdherentQuiConsulteLaReservationDunAutreRecoit403() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(tokenAdherentB);

        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/reservations/" + reservationIdDeA,
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
    }
}