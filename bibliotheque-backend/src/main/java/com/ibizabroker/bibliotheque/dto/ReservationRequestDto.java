package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * DTO d'entrée pour la création d'une réservation.
 * Le client n'envoie que livreId et adherentId : tout le reste (dates, statut)
 * est déterminé par le serveur.
 */
@Data
public class ReservationRequestDto {

    @NotNull(message = "livreId est obligatoire")
    @Schema(description = "Identifiant du livre à réserver", example = "3")
    private Integer livreId;

    @NotNull(message = "adherentId est obligatoire")
    @Schema(description = "Identifiant de l'adhérent qui effectue la réservation", example = "7")
    private Integer adherentId;
}