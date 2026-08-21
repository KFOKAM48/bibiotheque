package com.ibizabroker.bibliotheque.dto;

import com.ibizabroker.bibliotheque.entity.StatutReservation;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Vue exposée par l'API : l'entité Reservation ne sort jamais du service.
 */
@Data
public class ReservationResponseDto {

    private Integer id;
    private Integer livreId;
    private String livreNom;
    private Integer adherentId;
    private String adherentNom;
    private LocalDateTime dateReservation;
    private LocalDateTime dateExpiration;
    private StatutReservation statut;

}
