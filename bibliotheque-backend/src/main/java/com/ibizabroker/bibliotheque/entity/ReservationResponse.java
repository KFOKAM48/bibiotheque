package com.ibizabroker.bibliotheque.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
public class ReservationResponse {

    @Schema(description = "Reservation ID", example = "1")
    private Integer reservationId;

    @Schema(description = "Book ID", example = "1")
    private Integer livreId;

    @Schema(description = "Adherent ID", example = "1")
    private Integer adherentId;

    @Schema(description = "Reservation date", example = "2026-08-21T10:00:00.000+00:00")
    private Date dateReservation;

    @Schema(description = "Expiration date", example = "2026-08-28T10:00:00.000+00:00")
    private Date dateExpiration;

    @Schema(description = "Reservation status", example = "EN_ATTENTE")
    private StatutReservation statut;
}
