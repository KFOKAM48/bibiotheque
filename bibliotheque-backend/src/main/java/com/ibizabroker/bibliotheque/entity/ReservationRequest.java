package com.ibizabroker.bibliotheque.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class ReservationRequest {

    @Schema(description = "Book ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "livreId is required")
    private Integer livreId;

    @Schema(description = "Adherent ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "adherentId is required")
    private Integer adherentId;
}
