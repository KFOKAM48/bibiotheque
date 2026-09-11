package com.ibizabroker.bibliotheque.dto;

import lombok.Data;
import java.util.Date;

@Data
public class ReservationResponseDTO {

    private Integer id;
    private Integer livreId;
    private Integer adherentId;
    private Date dateReservation;
    private Date dateExpiration;
    private String statut;

    public static ReservationResponseDTO depuis(com.ibizabroker.bibliotheque.entity.Reservation reservation) {
        ReservationResponseDTO dto = new ReservationResponseDTO();
        dto.setId(reservation.getId());
        dto.setLivreId(reservation.getLivreId());
        dto.setAdherentId(reservation.getAdherentId());
        dto.setDateReservation(reservation.getDateReservation());
        dto.setDateExpiration(reservation.getDateExpiration());
        dto.setStatut(reservation.getStatut().name());
        return dto;
    }
}