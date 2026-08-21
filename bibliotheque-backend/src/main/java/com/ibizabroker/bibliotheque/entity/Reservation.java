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
    private Integer id;

    // "livre" : relation obligatoire vers Livre (entite Books existante)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livre_id", nullable = false)
    private Books livre;

    // "adherent" : relation obligatoire vers l'entite utilisateur du projet (Users)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adherent_id", nullable = false)
    private Users adherent;

    // Generee par le serveur, jamais fournie par le client (updatable = false
    // rend ca explicite : meme un save() ulterieur ne pourra pas l'ecraser).
    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "date_reservation", nullable = false, updatable = false)
    private Date dateReservation;

    // Calculee cote serveur : dateReservation + 7 jours (RG-04)
    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "date_expiration", nullable = false)
    private Date dateExpiration;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation statut;
}
