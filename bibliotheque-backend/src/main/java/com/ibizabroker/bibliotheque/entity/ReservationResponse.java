package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import java.util.Date;

@Data
public class ReservationResponse {

    private Integer id;
    private Integer livreId;
    private String livreNom;
    private Integer adherentId;
    private String adherentNom;
    private Date dateReservation;
    private Date dateExpiration;
    private ReservationStatut statut;

    public static ReservationResponse fromEntity(Reservation r) {
        ReservationResponse dto = new ReservationResponse();
        dto.setId(r.getId());
        dto.setLivreId(r.getLivre().getBookId());
        dto.setLivreNom(r.getLivre().getBookName());
        dto.setAdherentId(r.getAdherent().getUserId());
        dto.setAdherentNom(r.getAdherent().getName());
        dto.setDateReservation(r.getDateReservation());
        dto.setDateExpiration(r.getDateExpiration());
        dto.setStatut(r.getStatut());
        return dto;
    }
}
