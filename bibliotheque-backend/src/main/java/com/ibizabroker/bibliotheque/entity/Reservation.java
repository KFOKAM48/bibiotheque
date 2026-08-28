package com.ibizabroker.bibliotheque.entity;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import lombok.Data;

import javax.persistence.*;
import java.util.Date;

/**
 * Entité représentant une réservation de livre dans la bibliothèque.
 * 
 * Règles de gestion associées :
 * - RG-01 : On ne peut réserver qu'un livre indisponible
 * - RG-02 : Un adhérent ne peut avoir qu'une seule réservation active par livre
 * - RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
 * - RG-04 : dateExpiration = dateReservation + 7 jours (calculé côté serveur)
 */
@Data
@Entity
@Table(name = "Reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer reservationId;

    /**
     * Le livre réservé. Obligatoire.
     * RG-01 : On ne peut réserver qu'un livre indisponible.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false)
    private Books livre;

    /**
     * L'adhérent qui fait la réservation. Obligatoire.
     * RG-02 : Un adhérent ne peut avoir qu'une seule réservation active par livre.
     * RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Users adherent;

    /**
     * Date et heure de la réservation.
     * Générée par le serveur, jamais fournie par le client.
     */
    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    @Column(nullable = false)
    private Date dateReservation;

    /**
     * Date et heure d'expiration de la réservation.
     * Calculée automatiquement : dateReservation + 7 jours (RG-04).
     */
    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    @Column(nullable = false)
    private Date dateExpiration;

    /**
     * Statut de la réservation.
     * Valeurs possibles : EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE
     * 
     * Statuts "actifs" : EN_ATTENTE, DISPONIBLE
     * Statuts "terminaux" : ANNULEE, EXPIREE, HONOREE (ne changent plus - RG-06)
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation statut;
}
