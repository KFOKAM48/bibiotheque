package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * Gestionnaire global d'exceptions pour tous les contrôleurs.
 * 
 * Ce composant intercepte les exceptions lancées par les contrôleurs
 * et les convertit en réponses HTTP appropriées avec des messages d'erreur
 * structurés et lisibles.
 * 
 * Gère :
 * - 400 Bad Request : erreurs de validation des DTOs
 * - 404 Not Found : ressources inconnues
 * - 409 Conflict : règles de gestion violées
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Gère les erreurs de validation des DTOs (400 Bad Request).
     * 
     * Se déclenche quand une annotation @Valid échoue sur un DTO.
     * Par exemple : @NotNull sur un champ null dans ReservationInputDTO.
     * 
     * @param ex l'exception de validation
     * @return ResponseEntity avec le code 400 et les messages d'erreur
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    /**
     * Gère les exceptions ConflictException (409 Conflict).
     * 
     * Se déclenche quand une règle de gestion est violée.
     * Par exemple : tentative de réserver un livre disponible (RG-01).
     * 
     * @param ex l'exception de conflit
     * @return ResponseEntity avec le code 409 et le message d'erreur
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflictException(ConflictException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("erreur", ex.getMessage());
        
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    /**
     * Gère les exceptions NotFoundException (404 Not Found).
     * 
     * Se déclenche quand une ressource demandée n'existe pas.
     * Par exemple : recherche d'un livre ou d'un adhérent inexistant.
     * 
     * @param ex l'exception de ressource non trouvée
     * @return ResponseEntity avec le code 404 et le message d'erreur
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFoundException(NotFoundException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("erreur", ex.getMessage());
        
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }
}
