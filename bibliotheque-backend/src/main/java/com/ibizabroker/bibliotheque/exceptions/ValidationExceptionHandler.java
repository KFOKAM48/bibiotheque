package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * Traduit les violations de contraintes d'un @RequestBody annoté @Valid en 400,
 * avec un message par champ manquant, et les règles de gestion enfreintes en 409.
 */
@RestControllerAdvice
public class ValidationExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidationException(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return errors;
    }

    /**
     * Le message nomme la règle enfreinte : il doit être renvoyé au client quelle que soit
     * la valeur de server.error.include-message.
     */
    @ExceptionHandler(RegleGestionException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> handleRegleGestionException(RegleGestionException exception) {
        Map<String, Object> error = new HashMap<>();
        error.put("status", HttpStatus.CONFLICT.value());
        error.put("error", HttpStatus.CONFLICT.getReasonPhrase());
        error.put("message", exception.getMessage());
        return error;
    }

    /**
     * Cloisonnement : un adhérent n'agit que sur ses propres réservations.
     */
    @ExceptionHandler(AccesRefuseException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, Object> handleAccesRefuseException(AccesRefuseException exception) {
        Map<String, Object> error = new HashMap<>();
        error.put("status", HttpStatus.FORBIDDEN.value());
        error.put("error", HttpStatus.FORBIDDEN.getReasonPhrase());
        error.put("message", exception.getMessage());
        return error;
    }
}
