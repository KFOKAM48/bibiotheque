package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * DTO (Data Transfer Object) d'entrée pour la création d'une réservation.
 * 
 * Ce DTO est ce que le CLIENT envoie au serveur.
 * Il ne contient que les champs obligatoires : livreId et adherentId.
 * 
 * Tous les autres champs (dateReservation, dateExpiration, statut)
 * sont déterminés PAR LE SERVEUR, jamais fournis par le client.
 * 
 * Conformément à l'exigence : "Le client n'envoie que livreId et adherentId.
 * Tout le reste est déterminé par le serveur."
 */
@Data
public class ReservationInputDTO {

    /**
     * Identifiant du livre à réserver.
     * Obligatoire (RG-01 : on ne peut réserver qu'un livre).
     */
    @NotNull(message = "Le champ 'livreId' est obligatoire")
    private Integer livreId;

    /**
     * Identifiant de l'adhérent qui fait la réservation.
     * Obligatoire (RG-02, RG-03 : vérifications sur l'adhérent).
     */
    @NotNull(message = "Le champ 'adherentId' est obligatoire")
    private Integer adherentId;
}
