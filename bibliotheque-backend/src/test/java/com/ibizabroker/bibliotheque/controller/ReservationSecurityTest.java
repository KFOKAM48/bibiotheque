package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.HashSet;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vérifie, sur le vrai contexte Spring (filtre JWT réel), que /api/reservations
 * exige désormais une authentification : livreId/adherentId restent fournis par
 * le client dans le corps de la requête (contrat imposé par l'énoncé), mais
 * l'appel lui-même doit être authentifié.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReservationSecurityTest {

    private static final String TEST_USERNAME = "reservation-security-test-user";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UsersRepository usersRepository;

    private Integer testUserId;

    @BeforeEach
    void createTestUser() {
        Users user = new Users();
        user.setUsername(TEST_USERNAME);
        user.setName("Reservation Security Test");
        user.setPassword("irrelevant");
        user.setRole(new HashSet<>());
        testUserId = usersRepository.save(user).getUserId();
    }

    @AfterEach
    void deleteTestUser() {
        usersRepository.deleteById(testUserId);
    }

    @Test
    void reservations_rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reservations_acceptsRequestWithValidJwt() throws Exception {
        UserDetails details = User.withUsername(TEST_USERNAME)
                .password("x")
                .authorities(Collections.emptyList())
                .build();
        String token = jwtUtil.generateToken(details);

        mockMvc.perform(get("/api/reservations").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }
}
