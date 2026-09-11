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

    @Schema(description = "Identifiant de l'adhérent qui fait la réservation. Ignoré pour les ADHERENTs (RS-04 : l'identité provient du token). Utilisé uniquement par les BIBLIOTHECAIREs pour créer une réservation pour un autre adhérent.", example = "2", required = false)
    private Integer adherentId;
}
