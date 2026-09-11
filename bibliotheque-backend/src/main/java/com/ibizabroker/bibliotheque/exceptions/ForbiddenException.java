package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Levée quand un utilisateur authentifié tente une action hors de ses droits.
 * Rendue en 403 : le 403 signifie « je sais qui vous êtes, mais vous n'avez
 * pas le droit », par opposition au 401 (token absent ou invalide).
 */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
