package com.ibizabroker.bibliotheque.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

// "Le client n'envoie que livreId et adherentId. Tout le reste est
// determine par le serveur." Le message personnalise sur @NotNull permet
// de repondre 400 en nommant precisement le champ manquant.
@Data
public class ReservationRequestDTO {

    @NotNull(message = "livreId est obligatoire")
    private Integer livreId;

    @NotNull(message = "adherentId est obligatoire")
    private Integer adherentId;
}
