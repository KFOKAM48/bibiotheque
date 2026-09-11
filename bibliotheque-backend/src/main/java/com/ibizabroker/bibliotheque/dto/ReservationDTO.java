package com.ibizabroker.bibliotheque.dto;

import com.ibizabroker.bibliotheque.entity.StatutReservation;
import lombok.Data;

import java.util.Date;

@Data
public class ReservationDTO {
    Integer id;
    Integer livreId;
    String livreNom;
    Integer adherentId;
    String adherentUsername;
    Date dateReservation;
    Date dateExpiration;
    StatutReservation statut;
}