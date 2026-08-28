package com.ibizabroker.bibliotheque.dto;

import lombok.Data;

/**
 * Nombre de réservations actives d'un adhérent, rapporté au quota de la RG-03.
 */
@Data
public class CompteurReservationsDto {

    private Integer adherentId;
    private String adherentNom;
    private long reservationsActives;
    private long quota;

}
