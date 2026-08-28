package com.ibizabroker.bibliotheque.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * Corps du POST /api/reservations. Le client n'envoie que livreId et adherentId :
 * tout le reste (dates, statut) est déterminé par le serveur.
 */
@Data
public class ReservationRequestDto {

    @NotNull(message = "livreId est obligatoire.")
    private Integer livreId;

    @NotNull(message = "adherentId est obligatoire.")
    private Integer adherentId;

}
