package com.ibizabroker.bibliotheque.entity;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import java.util.Date;

public class ReservationResponse {

    private Integer id;
    private Integer livreId;
    private String livreNom;
    private Integer adherentId;
    private String adherentNom;

    @JsonSerialize(using = JsonDataSerializer.class)
    private Date dateReservation;

    @JsonSerialize(using = JsonDataSerializer.class)
    private Date dateExpiration;

    private ReservationStatut statut;

    public ReservationResponse() {}

    public ReservationResponse(Reservation reservation) {
        this.id = reservation.getId();
        this.livreId = reservation.getLivre().getBookId();
        this.livreNom = reservation.getLivre().getBookName();
        this.adherentId = reservation.getAdherent().getUserId();
        this.adherentNom = reservation.getAdherent().getName();
        this.dateReservation = reservation.getDateReservation();
        this.dateExpiration = reservation.getDateExpiration();
        this.statut = reservation.getStatut();
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getLivreId() { return livreId; }
    public void setLivreId(Integer livreId) { this.livreId = livreId; }

    public String getLivreNom() { return livreNom; }
    public void setLivreNom(String livreNom) { this.livreNom = livreNom; }

    public Integer getAdherentId() { return adherentId; }
    public void setAdherentId(Integer adherentId) { this.adherentId = adherentId; }

    public String getAdherentNom() { return adherentNom; }
    public void setAdherentNom(String adherentNom) { this.adherentNom = adherentNom; }

    public Date getDateReservation() { return dateReservation; }
    public void setDateReservation(Date dateReservation) { this.dateReservation = dateReservation; }

    public Date getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(Date dateExpiration) { this.dateExpiration = dateExpiration; }

    public ReservationStatut getStatut() { return statut; }
    public void setStatut(ReservationStatut statut) { this.statut = statut; }
}
