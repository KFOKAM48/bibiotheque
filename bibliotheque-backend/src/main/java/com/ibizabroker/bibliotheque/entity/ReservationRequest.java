package com.ibizabroker.bibliotheque.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

@Getter
@Setter
public class ReservationRequest {
    @Schema(description = "Identifiant du livre a reserver", example = "3")
    @NotNull(message = "livreId est obligatoire")
    private Integer livreId;

    @Schema(description = "Identifiant de l'adherent qui reserve", example = "12")
    @NotNull(message = "adherentId est obligatoire")
    private Integer adherentId;

}
