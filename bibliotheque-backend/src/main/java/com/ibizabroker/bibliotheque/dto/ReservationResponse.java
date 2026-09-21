package com.ibizabroker.bibliotheque.dto;

import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import lombok.Data;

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
