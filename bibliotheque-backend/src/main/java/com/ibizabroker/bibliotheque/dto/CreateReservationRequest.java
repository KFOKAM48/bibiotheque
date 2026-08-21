package com.ibizabroker.bibliotheque.dto;

import lombok.Data;

@Data
public class CreateReservationRequest {
    private Integer livreId;
    private Integer adherentId;
}
