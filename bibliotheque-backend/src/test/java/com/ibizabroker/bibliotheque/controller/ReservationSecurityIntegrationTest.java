package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.configuration.JwtAuthenticationEntryPoint;
import com.ibizabroker.bibliotheque.configuration.JwtRequestFilter;
import com.ibizabroker.bibliotheque.configuration.WebSecurityConfiguration;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.service.JwtService;
import com.ibizabroker.bibliotheque.service.ReservationService;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservationController.class)
@Import({WebSecurityConfiguration.class, JwtRequestFilter.class, JwtAuthenticationEntryPoint.class,
        JwtUtil.class, ReservationService.class})
class ReservationSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtUtil jwtUtil;

    @MockBean private JwtService jwtService;
    @MockBean private ReservationRepository reservationRepository;
    @MockBean private BooksRepository booksRepository;
    @MockBean private UsersRepository usersRepository;

    private String adherentToken;

    @BeforeEach
    void setUp() {
        User adherentDetails = new User("adherent-1", "secret",
                Collections.singleton(new SimpleGrantedAuthority("ROLE_ADHERENT")));
        adherentToken = jwtUtil.generateToken(adherentDetails);
        when(jwtService.loadUserByUsername("adherent-1")).thenReturn(adherentDetails);

        Users adherent = new Users();
        adherent.setUserId(1);
        adherent.setUsername("adherent-1");
        when(usersRepository.findByUsername("adherent-1")).thenReturn(Optional.of(adherent));
    }

    @Test
    void getReservations_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getReservations_withAdherentToken_returns200() throws Exception {
        when(reservationRepository.findByAdherentUserId(1)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/reservations").header("Authorization", "Bearer " + adherentToken))
                .andExpect(status().isOk());
    }

    @Test
    void getOtherAdherentReservation_withAdherentToken_returns403() throws Exception {
        Users otherAdherent = new Users();
        otherAdherent.setUserId(2);
        Reservation reservation = new Reservation();
        reservation.setId(42);
        reservation.setAdherent(otherAdherent);
        when(reservationRepository.findById(42)).thenReturn(Optional.of(reservation));

        mockMvc.perform(get("/api/reservations/42").header("Authorization", "Bearer " + adherentToken))
                .andExpect(status().isForbidden());
    }
}
