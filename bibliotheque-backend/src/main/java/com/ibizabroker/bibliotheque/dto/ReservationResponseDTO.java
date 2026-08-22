package com.ibizabroker.bibliotheque.dto;

import com.ibizabroker.bibliotheque.entity.Statut;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO de sortie. L'entité Reservation ne sort jamais du service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationResponseDTO {

    private Integer id;
    private Integer livreId;
    private String livreName;
    private Integer adherentId;
    private String adherentUsername;
    private LocalDateTime dateReservation;
    private LocalDateTime dateExpiration;
    private Statut statut;
}
