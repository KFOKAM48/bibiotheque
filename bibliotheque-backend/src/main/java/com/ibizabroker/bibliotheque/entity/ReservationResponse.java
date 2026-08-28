package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import java.util.Date;

@Data
public class ReservationResponse {
    private Integer id;
    private Integer livreId;
    private String livreTitre;
    private Integer adherentId;
    private String adherentNom;
    private Date dateReservation;
    private Date dateExpiration;
    private StatutReservation statut;
}
