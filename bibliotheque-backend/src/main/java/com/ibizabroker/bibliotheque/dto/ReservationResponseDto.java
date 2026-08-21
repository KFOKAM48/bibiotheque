package com.ibizabroker.bibliotheque.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservationResponseDto {

    @JsonProperty("id")
    private Integer id;

    @JsonProperty("livreId")
    private Integer bookId;

    @JsonProperty("livreNom")
    private String bookName;

    @JsonProperty("adherentId")
    private Integer memberId;

    @JsonProperty("adherentNom")
    private String memberName;

    @JsonProperty("dateReservation")
    private LocalDateTime reservationDate;

    @JsonProperty("dateExpiration")
    private LocalDateTime expirationDate;

    @JsonProperty("statut")
    private ReservationStatus status;

}
