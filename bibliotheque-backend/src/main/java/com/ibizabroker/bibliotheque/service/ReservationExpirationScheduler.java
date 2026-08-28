package com.ibizabroker.bibliotheque.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpirationScheduler {
    @Autowired
    private ReservationService reservationService;

    @Scheduled(fixedRate = 60 * 60 * 1000)
    public void expirerLesReservationsPerimees() {
        reservationService.expirerReservationsPerimees();
    }
}
