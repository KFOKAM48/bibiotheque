package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.configuration.JwtAuthenticationEntryPoint;
import com.ibizabroker.bibliotheque.configuration.JwtRequestFilter;
import com.ibizabroker.bibliotheque.configuration.WebSecurityConfiguration;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.enums.StatusReservation;
import com.ibizabroker.bibliotheque.service.JwtService;
import com.ibizabroker.bibliotheque.service.ReservationService;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservationController.class)
@Import({
        WebSecurityConfiguration.class,
        JwtAuthenticationEntryPoint.class,
        JwtRequestFilter.class,
        JwtUtil.class,
        ReservationService.class
})
class ReservationSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReservationRepository reservationRepository;

    @MockBean
    private BooksRepository booksRepository;

    @MockBean
    private UsersRepository usersRepository;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private JwtUtil jwtUtil;

    private UserDetails adherentConnecte;
    private UserDetails bibliothecaireConnecte;

    @BeforeEach
    void setUp() {
        adherentConnecte = org.springframework.security.core.userdetails.User
                .withUsername("adherent1")
                .password("password")
                .authorities(new SimpleGrantedAuthority("ROLE_ADHERENT"))
                .build();
        bibliothecaireConnecte = org.springframework.security.core.userdetails.User
                .withUsername("bibliothecaire1")
                .password("password")
                .authorities(new SimpleGrantedAuthority("ROLE_BIBLIOTHECAIRE"))
                .build();
    }

    @Test
    void listerReservations_sansToken_retourne401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listerReservations_avecAdherent_retourne200() throws Exception {
        Users adherent = utilisateur(1, "adherent1");
        Reservation reservation = reservation(10, 7, 1);
        Books livre = new Books();
        livre.setBookId(7);
        livre.setBookName("Livre réservé");

        when(usersRepository.findByUsername("adherent1")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentId(1)).thenReturn(Collections.singletonList(reservation));
        when(booksRepository.findById(7)).thenReturn(Optional.of(livre));
        when(usersRepository.findById(1)).thenReturn(Optional.of(adherent));

        when(jwtService.loadUserByUsername("adherent1")).thenReturn(adherentConnecte);

        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", bearer(adherentConnecte)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].adherentId").value(1))
                .andExpect(jsonPath("$[0].adherentUsername").value("adherent1"));

        verify(reservationRepository).findByAdherentId(1);
    }

    @Test
    void consulterReservation_dunAutreAdherent_retourne403() throws Exception {
        when(reservationRepository.findById(42))
                .thenReturn(Optional.of(reservation(42, 7, 2)));
        when(usersRepository.findByUsername("adherent1"))
                .thenReturn(Optional.of(utilisateur(1, "adherent1")));
        when(jwtService.loadUserByUsername("adherent1")).thenReturn(adherentConnecte);

        mockMvc.perform(get("/api/reservations/42")
                        .header("Authorization", bearer(adherentConnecte)))
                .andExpect(status().isForbidden());
    }

    @Test
    void creerReservation_auNomDunAutreAdherent_retourne403() throws Exception {
        when(usersRepository.findByUsername("adherent1"))
                .thenReturn(Optional.of(utilisateur(1, "adherent1")));
        when(jwtService.loadUserByUsername("adherent1")).thenReturn(adherentConnecte);

        mockMvc.perform(post("/api/reservations")
                        .header("Authorization", bearer(adherentConnecte))
                        .contentType("application/json")
                        .content("{\"livreId\":7,\"adherentId\":2}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void supprimerReservation_enTantQuAdherent_retourne403() throws Exception {
        when(jwtService.loadUserByUsername("adherent1")).thenReturn(adherentConnecte);

        mockMvc.perform(delete("/api/reservations/42")
                        .header("Authorization", bearer(adherentConnecte)))
                .andExpect(status().isForbidden());
    }

    @Test
    void supprimerReservation_enTantQueBibliothecaire_retourne204() throws Exception {
        when(jwtService.loadUserByUsername("bibliothecaire1")).thenReturn(bibliothecaireConnecte);
        when(reservationRepository.findById(42))
                .thenReturn(Optional.of(reservation(42, 7, 1)));

        mockMvc.perform(delete("/api/reservations/42")
                        .header("Authorization", bearer(bibliothecaireConnecte)))
                .andExpect(status().isNoContent());
    }

    private String bearer(UserDetails userDetails) {
        return "Bearer " + jwtUtil.generateToken(userDetails);
    }

    private Users utilisateur(Integer id, String username) {
        Users user = new Users();
        user.setUserId(id);
        user.setUsername(username);
        return user;
    }

    private Reservation reservation(Integer id, Integer livreId, Integer adherentId) {
        Reservation reservation = new Reservation();
        reservation.setReservationId(id);
        reservation.setLivreId(livreId);
        reservation.setAdherentId(adherentId);
        reservation.setStatut(StatusReservation.EN_ATTENTE);
        return reservation;
    }
}
