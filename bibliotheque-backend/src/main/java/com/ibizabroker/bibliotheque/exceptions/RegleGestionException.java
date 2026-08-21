package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Levée quand une règle de gestion est enfreinte. Le message nomme la règle (RG-01 à RG-06).
 */
@ResponseStatus(value = HttpStatus.CONFLICT)
public class RegleGestionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RegleGestionException(String message) {
        super(message);
    }
}
