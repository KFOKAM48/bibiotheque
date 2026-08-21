package com.ibizabroker.bibliotheque.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class ReservationResponseDTO {
    private Integer id;
    private Integer livreId;
    private String livreNom;
    private Integer adherentId;
    private String adherentNom;
    private String adherentUsername;

    @JsonFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private Date dateReservation;

    @JsonFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private Date dateExpiration;

    private ReservationStatut statut;

    public static ReservationResponseDTO fromEntity(Reservation r) {
        ReservationResponseDTO dto = new ReservationResponseDTO();
        dto.setId(r.getId());
        dto.setLivreId(r.getLivre().getBookId());
        dto.setLivreNom(r.getLivre().getBookName());
        dto.setAdherentId(r.getAdherent().getUserId());
        dto.setAdherentNom(r.getAdherent().getName());
        dto.setAdherentUsername(r.getAdherent().getUsername());
        dto.setDateReservation(r.getDateReservation());
        dto.setDateExpiration(r.getDateExpiration());
        dto.setStatut(r.getStatut());
        return dto;
    }
}
