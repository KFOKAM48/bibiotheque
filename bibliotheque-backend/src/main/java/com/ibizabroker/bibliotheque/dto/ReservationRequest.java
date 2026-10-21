package com.ibizabroker.bibliotheque.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
@Schema(description = "DTO d'entrée pour la création d'une réservation")
public class ReservationRequest {

    @NotNull(message = "livreId est obligatoire")
    @Schema(description = "Identifiant du livre à réserver", example = "1", required = true)
    private Integer livreId;

    @NotNull(message = "adherentId est obligatoire")
    @Schema(description = "Identifiant de l'adhérent qui fait la réservation", example = "2", required = true)
    private Integer adherentId;
}
