package com.ibizabroker.bibliotheque.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class ReservationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sansTokenLAccesEstRefuseAvec401() throws Exception {
        mockMvc.perform(get("/api/reservations"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "Client", roles = {"User"})
    void avecUnTokenAdherentLAccesEstAutoriseAvec200() throws Exception {
        mockMvc.perform(get("/api/reservations"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "Client", roles = {"User"})
    void unAdherentAccedantALaReservationDUnAutreRecoit403() throws Exception {
        mockMvc.perform(get("/api/reservations/8"))
            .andExpect(status().isForbidden());
    }
}