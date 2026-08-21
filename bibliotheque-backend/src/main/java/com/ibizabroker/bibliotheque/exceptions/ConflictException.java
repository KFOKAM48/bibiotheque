package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception lancée lorsqu'une règle de gestion est violée.
 * 
 * Retourne un code HTTP 409 (Conflict) indiquant un conflit
 * avec l'état actuel du système.
 * 
 * Utilisée pour les règles de gestion RG-01 à RG-06 :
 * - RG-01 : On ne peut réserver qu'un livre indisponible
 * - RG-02 : Un adhérent ne peut avoir qu'une seule réservation active par livre
 * - RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives
 * - RG-05 : Annulation impossible avec un statut terminal
 * - RG-06 : Statut terminal ne peut plus changer
 */
@ResponseStatus(value = HttpStatus.CONFLICT)
public class ConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructeur avec message d'erreur.
     * 
     * @param message le message décrivant la règle de gestion violée
     */
    public ConflictException(String message) {
        super(message);
    }
}
