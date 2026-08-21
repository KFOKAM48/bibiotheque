package com.ibizabroker.bibliotheque.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Fait passer automatiquement en EXPIREE les réservations dont la date d'expiration est dépassée.
 */
@Component
public class ReservationExpirationScheduler {

    @Autowired
    private ReservationService reservationService;

    @Scheduled(cron = "0 0 * * * *")
    public void expireOutdatedReservations() {
        int expirees = reservationService.expireOutdatedReservations();
        if (expirees > 0) {
            System.out.println(expirees + " réservation(s) sont passées au statut EXPIREE.");
        }
    }
}
