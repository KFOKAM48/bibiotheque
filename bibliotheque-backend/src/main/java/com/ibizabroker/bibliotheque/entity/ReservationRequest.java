package com.ibizabroker.bibliotheque.entity;

public class ReservationRequest {

    private Integer livreId;
    private Integer adherentId;

    public ReservationRequest() {}

    public ReservationRequest(Integer livreId, Integer adherentId) {
        this.livreId = livreId;
        this.adherentId = adherentId;
    }

    public Integer getLivreId() {
        return livreId;
    }

    public void setLivreId(Integer livreId) {
        this.livreId = livreId;
    }

    public Integer getAdherentId() {
        return adherentId;
    }

    public void setAdherentId(Integer adherentId) {
        this.adherentId = adherentId;
    }
}
