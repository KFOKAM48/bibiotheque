package com.ibizabroker.bibliotheque.dto;

import java.util.Date;

public class ReservationResponseDTO {
    private Integer id;
    private String livreTitre;
    private String livreAuteur;
    private String adherentNom;
    private Date dateReservation;
    private Date dateExpiration;
    private String statut;

    // Getters et Setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getLivreTitre() { return livreTitre; }
    public void setLivreTitre(String livreTitre) { this.livreTitre = livreTitre; }

    public String getLivreAuteur() { return livreAuteur; }
    public void setLivreAuteur(String livreAuteur) { this.livreAuteur = livreAuteur; }

    public String getAdherentNom() { return adherentNom; }
    public void setAdherentNom(String adherentNom) { this.adherentNom = adherentNom; }

    public Date getDateReservation() { return dateReservation; }
    public void setDateReservation(Date dateReservation) { this.dateReservation = dateReservation; }

    public Date getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(Date dateExpiration) { this.dateExpiration = dateExpiration; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}