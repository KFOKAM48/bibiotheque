package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 403 Forbidden — « Je sais qui vous êtes, mais vous n'avez pas le droit. »
 * Utilisé pour RS-02, RS-03 : un utilisateur authentifié qui tente une action
 * ou un accès qui ne lui est pas permis.
 */
@ResponseStatus(value = HttpStatus.FORBIDDEN)
public class ForbiddenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ForbiddenException(String message) {
        super(message);
    }
}