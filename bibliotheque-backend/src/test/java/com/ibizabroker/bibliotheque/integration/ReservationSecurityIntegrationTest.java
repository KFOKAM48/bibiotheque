package com.ibizabroker.bibliotheque.integration;

import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.testdata.TestAuthHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test d'intégration de la sécurité sur GET /api/reservations.
 * La chaîne de filtres JWT réelle est utilisée (JwtRequestFilter inclus).
 * Les tokens sont émis par le vrai JwtUtil via AuthenticationManager,
 * les données de test sont posées par TestAuthHelper.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Sécurité de GET /api/reservations (RS-01, RS-03, RS-05)")
class ReservationSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAuthHelper testAuthHelper;

    @Autowired
    private AuthenticationManager authenticationManager;

    private String tokenAdherentA;
    private String tokenAdherentB;
    private Integer idReservationDeA;

    @BeforeEach
    void peuplerLaBase() {
        Users adherentA = testAuthHelper.creerAdherent("adherent.a", "Adhérent A");
        Users adherentB = testAuthHelper.creerAdherent("adherent.b", "Adhérent B");
        idReservationDeA = testAuthHelper.creerReservation(adherentA);
        testAuthHelper.creerReservation(adherentB);

        tokenAdherentA = testAuthHelper.emettreToken(adherentA.getUsername(), authenticationManager);
        tokenAdherentB = testAuthHelper.emettreToken(adherentB.getUsername(), authenticationManager);
    }

    @Test
    @DisplayName("RS-01 : sans token, l'endpoint renvoie 401")
    void sansTokenLendpointRenvoie401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("RS-05 : avec un token ADHERENT, la liste ne contient que ses réservations")
    void avecTokenAdherentLaListeNeContientQueSesReservations() throws Exception {
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer " + tokenAdherentB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.adherent.username == 'adherent.a')]").isEmpty())
                .andExpect(jsonPath("$[?(@.adherent.username == 'adherent.b')]").isNotEmpty());
    }

    @Test
    @DisplayName("RS-03 : un ADHERENT qui consulte la réservation d'un autre reçoit 403")
    void unAdherentQuiConsulteLaReservationDUnAutreRecoit403() throws Exception {
        MvcResult resultat = mockMvc.perform(get("/api/reservations/{id}", idReservationDeA)
                        .header("Authorization", "Bearer " + tokenAdherentB))
                .andExpect(status().isForbidden())
                .andReturn();

        // Le corps est loggé pour diagnostic ; l'assertion porte sur le statut,
        // qui matérialise à lui seul la règle RS-03.
        System.out.println("[TEST RS-03] Corps de la réponse 403 : " + resultat.getResponse().getContentAsString());
    }
}
