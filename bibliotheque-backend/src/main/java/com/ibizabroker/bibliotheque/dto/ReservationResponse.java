package com.ibizabroker.bibliotheque.dto;

import lombok.Data;

import com.ibizabroker.bibliotheque.entity.ReservationStatut;

import java.util.Date;

@Data
public class ReservationResponse {
    private Integer reservationId;
    private Integer livreId;
    private String livreNom;
    private Integer adherentId;
    private String adherentNom;
    private Date dateReservation;
    private Date dateExpiration;
    private ReservationStatut statut;
}