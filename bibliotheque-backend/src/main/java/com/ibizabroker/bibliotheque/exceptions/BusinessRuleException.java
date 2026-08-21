package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Levée quand une règle de gestion (RG-01 à RG-06) est enfreinte.
 * Le message doit toujours nommer la règle enfreinte, jamais "erreur serveur".
 */
@ResponseStatus(value = HttpStatus.CONFLICT)
public class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}