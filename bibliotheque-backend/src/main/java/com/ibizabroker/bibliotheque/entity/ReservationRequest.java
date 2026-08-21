package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class ReservationRequest {

    @NotNull(message = "livreId est obligatoire")
    private Integer livreId;

    @NotNull(message = "adherentId est obligatoire")
    private Integer adherentId;
}
