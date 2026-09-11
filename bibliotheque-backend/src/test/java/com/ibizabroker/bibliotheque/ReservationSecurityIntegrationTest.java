package com.ibizabroker.bibliotheque;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Calendar;
import java.util.Date;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReservationSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UsersRepository usersRepository;
    @Autowired private BooksRepository booksRepository;
    @Autowired private ReservationRepository reservationRepository;

    private Users a2;
    private Users a3;
    private Reservation reservationA2;
    private Reservation reservationA3;

    @BeforeEach
    void setUp() {
        reservationRepository.deleteAll();
        a2 = usersRepository.findByUsername("A2").orElseThrow();
        a3 = usersRepository.findByUsername("A3").orElseThrow();
        Books book = booksRepository.findAll().stream()
                .filter(candidate -> "B2".equals(candidate.getBookName()))
                .findFirst()
                .orElseThrow();
        reservationA2 = reservationRepository.save(reservation(book, a2));
        reservationA3 = reservationRepository.save(reservation(book, a3));
    }

    @Test
    void getReservationsSansTokenRetourne401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getReservationsAvecAdherentRetourneSeulementLesSiennes() throws Exception {
        mockMvc.perform(get("/api/reservations")
                        .param("adherentId", a3.getUserId().toString())
                        .header("Authorization", bearer("A2", "a2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[*].adherentId", everyItem(is(a2.getUserId()))));
    }

    @Test
    void getReservationAutreAdherentRetourne403() throws Exception {
        mockMvc.perform(get("/api/reservations/{id}", reservationA3.getReservationId())
                        .header("Authorization", bearer("A2", "a2")))
                .andExpect(status().isForbidden());
    }

    @Test
    void annulerReservationAutreAdherentRetourne403() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/reservations/{id}/annuler", reservationA3.getReservationId())
                        .header("Authorization", bearer("A2", "a2")))
                .andExpect(status().isForbidden());
    }

    @Test
    void creerPourUnAutreAdherentRetourne403() throws Exception {
        String body = "{\"livreId\":" + reservationA2.getLivre().getBookId()
                + ",\"adherentId\":" + a3.getUserId() + "}";
        mockMvc.perform(post("/api/reservations")
                        .header("Authorization", bearer("A2", "a2"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void supprimerCommeAdherentRetourne403() throws Exception {
        mockMvc.perform(delete("/api/reservations/{id}", reservationA2.getReservationId())
                        .header("Authorization", bearer("A2", "a2")))
                .andExpect(status().isForbidden());
    }

    @Test
    void bibliothecaireVoitToutesLesReservations() throws Exception {
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", bearer("A1", "a1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void tokenInvalideRetourne401() throws Exception {
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer token-invalide"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authentificationNeRetourneJamaisLeHashDuMotDePasse() throws Exception {
        mockMvc.perform(post("/authenticate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"A2\",\"password\":\"a2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void adherentNePeutPasListerLesUtilisateurs() throws Exception {
        mockMvc.perform(get("/admin/users")
                        .header("Authorization", bearer("A2", "a2")))
                .andExpect(status().isForbidden());
    }

    private String bearer(String username, String password) throws Exception {
        String response = mockMvc.perform(post("/authenticate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(response, "$.jwtToken");
    }

    private Reservation reservation(Books book, Users adherent) {
        Date now = new Date();
        Calendar expiration = Calendar.getInstance();
        expiration.setTime(now);
        expiration.add(Calendar.DATE, 7);
        Reservation reservation = new Reservation();
        reservation.setLivre(book);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(now);
        reservation.setDateExpiration(expiration.getTime());
        reservation.setStatut(ReservationStatut.EN_ATTENTE);
        return reservation;
    }
}
