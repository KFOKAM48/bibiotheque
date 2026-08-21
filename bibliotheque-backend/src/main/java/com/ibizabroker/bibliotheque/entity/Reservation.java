package com.ibizabroker.bibliotheque.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "Reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "book_id", nullable = false)
    private Books livre;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private Users adherent;

    // RG-04 : générée par le serveur, jamais fournie par le client
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private Date dateReservation;

    // RG-04 : dateExpiration = dateReservation + 7 jours, calculée côté serveur
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private Date dateExpiration;

    @Enumerated(EnumType.STRING)
    private StatutReservation statut;
}
