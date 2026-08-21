package com.ibizabroker.bibliotheque.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * DTO d'entrée pour la création d'une réservation.
 * Le client n'envoie que livreId et adherentId : tout le reste
 * (dateReservation, dateExpiration, statut) est déterminé par le serveur.
 */
@Data
public class ReservationRequestDTO {

    @NotNull(message = "livreId est obligatoire")
    private Integer livreId;

    @NotNull(message = "adherentId est obligatoire")
    private Integer adherentId;
}
