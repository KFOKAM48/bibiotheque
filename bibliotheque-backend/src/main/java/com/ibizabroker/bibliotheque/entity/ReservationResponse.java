package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import java.util.Date;

@Data
public class ReservationResponse {
    private Integer reservationId;
    private Integer bookId;
    private String bookName;
    private Integer userId;
    private String userName;
    private Date dateReservation;
    private Date dateExpiration;
    private StatutReservation statut;
}
