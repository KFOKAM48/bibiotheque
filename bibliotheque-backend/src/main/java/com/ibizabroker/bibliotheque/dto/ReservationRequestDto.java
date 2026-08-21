package com.ibizabroker.bibliotheque.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * Charge utile acceptee en entree : le client n'envoie que les deux identifiants,
 * tout le reste (dates, statut) est determine par le serveur.
 */
@Data
public class ReservationRequestDto {

    @NotNull(message = "livreId est obligatoire.")
    @JsonProperty("livreId")
    private Integer bookId;

    @NotNull(message = "adherentId est obligatoire.")
    @JsonProperty("adherentId")
    private Integer memberId;

}
