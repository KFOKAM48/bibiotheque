package com.ibizabroker.bibliotheque.dto;

import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.enums.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReservationResponse {
    private Integer reservationId;
    private Books livre;
    private Users adherent;
    private LocalDateTime dateReservation;
    private LocalDateTime dateExpiration;
    private StatutReservation statut;

    public ReservationResponse(Integer reservationId, Books livre, Users adherent,
                                LocalDateTime dateReservation, LocalDateTime dateExpiration,
                                StatutReservation statut) {
        this.reservationId = reservationId;
        this.livre = livre;
        this.adherent = adherent;
        this.dateReservation = dateReservation;
        this.dateExpiration = dateExpiration;
        this.statut = statut;
    }
}
