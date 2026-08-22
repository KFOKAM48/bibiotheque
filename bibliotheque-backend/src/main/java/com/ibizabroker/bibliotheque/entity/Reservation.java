package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "Reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    Integer id;

    @Column(nullable = false)
    Integer livreId;

    @Column(nullable = false)
    Integer adherentId;

    @Column(nullable = false, updatable = false)
    LocalDateTime dateReservation;

    @Column(nullable = false)
    LocalDateTime dateExpiration;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Statut statut;
}
