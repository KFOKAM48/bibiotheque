package com.ibizabroker.bibliotheque.entity;

/**
 * Énumération des statuts possibles pour une réservation.
 * 
 * - EN_ATTENTE : réservation créée, en attente de disponibilité
 * - DISPONIBLE : le livre est devenu disponible, l'adhérent peut l'emprunter
 * - ANNULEE : réservation annulée par l'adhérent ou l'administrateur
 * - EXPIREE : la date d'expiration est dépassée
 * - HONOREE : l'adhérent a emprunté le livre
 */
public enum StatutReservation {
    EN_ATTENTE,
    DISPONIBLE,
    ANNULEE,
    EXPIREE,
    HONOREE
}
