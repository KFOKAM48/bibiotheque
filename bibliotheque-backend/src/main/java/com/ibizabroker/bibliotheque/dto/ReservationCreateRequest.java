package com.ibizabroker.bibliotheque.dto;

import lombok.Data;

@Data
public class ReservationCreateRequest {

    private Integer livreId;

    private Integer adherentId;
}
