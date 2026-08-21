package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import java.util.Date;

/**
 * DTO (Data Transfer Object) de sortie pour la réservation.
 * 
 * Ce DTO est ce que le SERVEUR envoie au CLIENT.
 * Il contient toutes les informations de la réservation que le client a besoin de voir.
 * 
 * L'entité Reservation ne doit JAMAIS sortir du service.
 * Ce DTO est la seule chose que le client reçoit.
 */
@Data
public class ReservationOutputDTO {

    /**
     * Identifiant unique de la réservation.
     */
    private Integer reservationId;

    /**
     * Identifiant du livre réservé.
     */
    private Integer livreId;

    /**
     * Nom du livre réservé.
     */
    private String livreNom;

    /**
     * Identifiant de l'adhérent.
     */
    private Integer adherentId;

    /**
     * Nom de l'adhérent.
     */
    private String adherentNom;

    /**
     * Date et heure de la réservation.
     * Générée automatiquement par le serveur.
     */
    private Date dateReservation;

    /**
     * Date et heure d'expiration de la réservation.
     * Calculée automatiquement : dateReservation + 7 jours (RG-04).
     */
    private Date dateExpiration;

    /**
     * Statut actuel de la réservation.
     * Valeurs : EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE
     */
    private StatutReservation statut;
}
