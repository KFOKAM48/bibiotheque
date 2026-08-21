package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Levee lorsqu'une regle de gestion est enfreinte. Le message nomme toujours
 * la regle concernee (RG-01 a RG-06) et se traduit par un HTTP 409.
 */
@ResponseStatus(value = HttpStatus.CONFLICT)
public class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
