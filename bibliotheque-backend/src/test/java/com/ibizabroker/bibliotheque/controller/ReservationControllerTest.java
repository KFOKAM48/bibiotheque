package com.ibizabroker.bibliotheque.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibizabroker.bibliotheque.configuration.JwtRequestFilter;
import com.ibizabroker.bibliotheque.configuration.WebSecurityConfiguration;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Statut;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.ReservationConflictException;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Le module Reservation est public (endpoints permitAll, comme /borrow/*) : cette slice
// de test exclut entièrement Spring Security (autoconfig + beans JWT custom) plutôt que
// de simuler une authentification hors sujet pour ce contrôleur.
@WebMvcTest(controllers = ReservationController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = {WebSecurityConfiguration.class, JwtRequestFilter.class}))
class ReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ReservationService reservationService;

    private ReservationResponseDTO sampleResponse() {
        return ReservationResponseDTO.builder()
                .id(50)
                .livreId(1)
                .livreName("Le Petit Prince")
                .adherentId(10)
                .adherentUsername("jdupont")
                .dateReservation(LocalDateTime.now())
                .dateExpiration(LocalDateTime.now().plusDays(7))
                .statut(Statut.EN_ATTENTE)
                .build();
    }

    // ---- POST /api/reservations ----

    @Test
    void create_returns201_withValidBody() throws Exception {
        when(reservationService.create(any())).thenReturn(sampleResponse());

        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setLivreId(1);
        request.setAdherentId(10);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
    }

    @Test
    void create_returns400_whenLivreIdMissing_messageNamesField() throws Exception {
        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setAdherentId(10);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("livreId")));
    }

    @Test
    void create_returns400_whenAdherentIdMissing_messageNamesField() throws Exception {
        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setLivreId(1);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("adherentId")));
    }

    @Test
    void create_returns404_whenServiceThrowsNotFound() throws Exception {
        when(reservationService.create(any())).thenThrow(new NotFoundException("Livre 999 introuvable"));

        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setLivreId(999);
        request.setAdherentId(10);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Livre 999 introuvable"));
    }

    @Test
    void create_returns409_whenServiceThrowsConflict() throws Exception {
        when(reservationService.create(any()))
                .thenThrow(new ReservationConflictException("RG-01: le livre est disponible, la réservation est refusée."));

        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setLivreId(2);
        request.setAdherentId(10);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("RG-01")));
    }

    // ---- GET /api/reservations ----

    @Test
    void getAll_returns200_withList() throws Exception {
        when(reservationService.findAll(null, null)).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(50));
    }

    @Test
    void getAll_passesStatutAndAdherentIdParamsToService() throws Exception {
        when(reservationService.findAll(Statut.EN_ATTENTE, 10)).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/reservations").param("statut", "EN_ATTENTE").param("adherentId", "10"))
                .andExpect(status().isOk());

        verify(reservationService).findAll(Statut.EN_ATTENTE, 10);
    }

    // ---- GET /api/reservations/{id} ----

    @Test
    void getById_returns200_whenFound() throws Exception {
        when(reservationService.findById(50)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/reservations/50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50));
    }

    @Test
    void getById_returns404_whenNotFound() throws Exception {
        when(reservationService.findById(999)).thenThrow(new NotFoundException("Réservation 999 introuvable"));

        mockMvc.perform(get("/api/reservations/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Réservation 999 introuvable"));
    }

    // ---- PATCH /api/reservations/{id}/annuler ----

    @Test
    void annuler_returns200_whenSuccess() throws Exception {
        ReservationResponseDTO annulee = sampleResponse();
        annulee.setStatut(Statut.ANNULEE);
        when(reservationService.annuler(50)).thenReturn(annulee);

        mockMvc.perform(patch("/api/reservations/50/annuler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"));
    }

    @Test
    void annuler_returns404_whenNotFound() throws Exception {
        when(reservationService.annuler(999)).thenThrow(new NotFoundException("Réservation 999 introuvable"));

        mockMvc.perform(patch("/api/reservations/999/annuler"))
                .andExpect(status().isNotFound());
    }

    @Test
    void annuler_returns409_whenConflict() throws Exception {
        when(reservationService.annuler(50))
                .thenThrow(new ReservationConflictException("RG-06: statut terminal, transition impossible."));

        mockMvc.perform(patch("/api/reservations/50/annuler"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("RG-06")));
    }

    // ---- DELETE /api/reservations/{id} ----

    @Test
    void delete_returns204_whenSuccess() throws Exception {
        mockMvc.perform(delete("/api/reservations/50"))
                .andExpect(status().isNoContent());

        verify(reservationService).delete(50);
    }

    @Test
    void delete_returns404_whenNotFound() throws Exception {
        org.mockito.Mockito.doThrow(new NotFoundException("Réservation 999 introuvable"))
                .when(reservationService).delete(999);

        mockMvc.perform(delete("/api/reservations/999"))
                .andExpect(status().isNotFound());
    }
}
