package com.ibizabroker.bibliotheque.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.ibizabroker.bibliotheque.entity.JsonDataSerializer;
import com.ibizabroker.bibliotheque.enums.StatusReservation;
import lombok.Data;

import java.util.Date;

@Data
public class ReservationResponseDTO {
    private Integer id;
    private Integer livreId;
    private String livreName;
    private Integer adherentId;
    private String adherentUsername;

    @JsonSerialize(using = JsonDataSerializer.class)
    private Date dateReservation;

    @JsonSerialize(using = JsonDataSerializer.class)
    private Date dateExpiration;

    private StatusReservation statut;
}
