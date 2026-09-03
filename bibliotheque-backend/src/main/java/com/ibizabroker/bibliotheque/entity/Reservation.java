package com.ibizabroker.bibliotheque.entity;

import lombok.Data;
import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "Reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    Integer livreId;
    Integer adherentId;

    @Temporal(TemporalType.TIMESTAMP)
    Date dateReservation;

    @Temporal(TemporalType.TIMESTAMP)
    Date dateExpiration;

    @Enumerated(EnumType.STRING)
    StatutReservation statut;

}