package com.ibizabroker.bibliotheque.exceptions;

/**
 * Un adhérent tente d'agir sur la réservation d'un autre adhérent.
 */
public class AccesRefuseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccesRefuseException(String message) {
        super(message);
    }
}
