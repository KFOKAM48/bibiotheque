package com.ibizabroker.bibliotheque.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.exceptions.ForbiddenException;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests d'intégration de sécurité pour les endpoints /api/reservations.
 * Utilise @SpringBootTest + @AutoConfigureMockMvc pour charger la configuration complète.
 * Vérifie RS-01 (authentification), RS-02 (rôles), RS-03 (propriété), RS-05 (filtrage).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReservationControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReservationService reservationService;

    @Autowired
    private ObjectMapper objectMapper;

    // ==================== RS-01 : Authentification requise ====================

    @Test
    void RS01_GET_allReservations_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void RS01_GET_reservationById_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/reservations/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void RS01_POST_reservation_withoutToken_returns401() throws Exception {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void RS01_PATCH_annuler_withoutToken_returns401() throws Exception {
        mockMvc.perform(patch("/api/reservations/1/annuler"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void RS01_DELETE_reservation_withoutToken_returns401() throws Exception {
        mockMvc.perform(delete("/api/reservations/1"))
                .andExpect(status().isUnauthorized());
    }

    // ==================== RS-01 : Avec token → accès autorisé ====================

    @Test
    @WithMockUser(roles = "ADHERENT")
    void RS01_GET_allReservations_withAdherentToken_returns200() throws Exception {
        when(reservationService.getAllReservations(any(), any()))
                .thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "BIBLIOTHECAIRE")
    void RS01_GET_allReservations_withBiblioToken_returns200() throws Exception {
        when(reservationService.getAllReservations(any(), any()))
                .thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk());
    }

    // ==================== RS-02 : ADHERENT ne peut pas supprimer ====================

    @Test
    @WithMockUser(roles = "ADHERENT")
    void RS02_DELETE_reservation_byAdherent_returns403() throws Exception {
        mockMvc.perform(delete("/api/reservations/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "BIBLIOTHECAIRE")
    void RS02_DELETE_reservation_byBibliothecaire_returns204() throws Exception {
        doNothing().when(reservationService).deleteReservation(1);

        mockMvc.perform(delete("/api/reservations/1"))
                .andExpect(status().isNoContent());
    }

    // ==================== RS-02 : ADHERENT peut créer et annuler ====================

    @Test
    @WithMockUser(roles = "ADHERENT")
    void RS02_POST_reservation_byAdherent_returns201() throws Exception {
        ReservationResponse response = new ReservationResponse();
        response.setId(1);
        response.setLivreId(1);
        response.setAdherentId(10);
        response.setStatut(StatutReservation.EN_ATTENTE);
        response.setDateReservation(new Date());
        response.setDateExpiration(new Date());

        when(reservationService.createReservation(any(ReservationRequest.class)))
                .thenReturn(response);

        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "ADHERENT")
    void RS02_PATCH_annuler_byAdherent_returns200() throws Exception {
        ReservationResponse response = new ReservationResponse();
        response.setId(1);
        response.setStatut(StatutReservation.ANNULEE);

        when(reservationService.annulerReservation(1)).thenReturn(response);

        mockMvc.perform(patch("/api/reservations/1/annuler"))
                .andExpect(status().isOk());
    }

    // ==================== RS-03 : ADHERENT ne voit pas les réservations d'un autre ====================

    @Test
    @WithMockUser(roles = "ADHERENT")
    void RS03_GET_otherAdherentReservation_returns403() throws Exception {
        when(reservationService.getReservationById(99))
                .thenThrow(new ForbiddenException(
                        "RS-03 : vous n'êtes pas autorisé à accéder à cette réservation."));

        mockMvc.perform(get("/api/reservations/99"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADHERENT")
    void RS03_PATCH_annuler_otherAdherentReservation_returns403() throws Exception {
        when(reservationService.annulerReservation(99))
                .thenThrow(new ForbiddenException(
                        "RS-03 : vous n'êtes pas autorisé à accéder à cette réservation."));

        mockMvc.perform(patch("/api/reservations/99/annuler"))
                .andExpect(status().isForbidden());
    }

    // ==================== RS-05 : Filtrage des résultats ====================

    @Test
    @WithMockUser(roles = "ADHERENT")
    void RS05_GET_allReservations_adherentReceivesFilteredList() throws Exception {
        ReservationResponse r1 = new ReservationResponse();
        r1.setId(1);
        r1.setAdherentId(10);
        r1.setStatut(StatutReservation.EN_ATTENTE);

        when(reservationService.getAllReservations(null, null))
                .thenReturn(Collections.singletonList(r1));

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].adherentId").value(10));
    }

    @Test
    @WithMockUser(roles = "BIBLIOTHECAIRE")
    void RS05_GET_allReservations_bibliothecaireReceivesAll() throws Exception {
        ReservationResponse r1 = new ReservationResponse();
        r1.setId(1);
        r1.setAdherentId(10);

        ReservationResponse r2 = new ReservationResponse();
        r2.setId(2);
        r2.setAdherentId(20);

        when(reservationService.getAllReservations(null, null))
                .thenReturn(Arrays.asList(r1, r2));

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].adherentId").value(10))
                .andExpect(jsonPath("$[1].adherentId").value(20));
    }
}
