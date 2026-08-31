package com.ibizabroker.bibliotheque.exceptions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Traduit les exceptions du domaine et de l'infrastructure en reponses HTTP.
 *
 * <p>Toutes les erreurs de l'API sortent avec le meme corps —
 * {@code {"status": "...", "message": "..."}} — quel que soit l'endroit ou elles
 * naissent. Un client n'a donc qu'une seule forme a savoir lire, et le message
 * dit toujours ce qui a ete refuse.
 *
 * <p><b>Pourquoi heriter de {@link ResponseEntityExceptionHandler}.</b> Le filet
 * de securite {@code @ExceptionHandler(Exception.class)} attrape, sans cette
 * classe mere, les exceptions standard de Spring MVC : un Content-Type non
 * supporte (415), une methode HTTP inconnue (405) ou une URL inexistante (404)
 * ressortiraient tous en 500. La classe mere leur garde leur code, et
 * {@link #handleExceptionInternal} reecrit simplement leur corps au format
 * commun.
 */
@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Champ obligatoire manquant ou valeur inacceptable dans la requête : 400. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Identifiant inconnu : 404. */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /** Règle de gestion violée : 409, avec le message qui nomme la règle enfreinte. */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, String>> handleBusinessRule(BusinessRuleException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Habilitation refusee : 403, avec un corps JSON plutot que la page d'erreur
     * du conteneur.
     *
     * <p>Couvre les deux origines du refus : {@code @PreAuthorize}, qui leve
     * avant meme d'entrer dans le controleur, et {@code AppelantCourant}, qui
     * leve depuis le controleur quand un adherent vise l'enregistrement d'un
     * autre. Les requetes sans jeton, elles, sont arretees bien plus tot par la
     * chaine de filtres et repondent 401 : elles ne passent pas par ici.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccesRefuse(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    /**
     * Identifiants de connexion refuses : 401.
     *
     * <p>Le libelle {@code INVALID_CREDENTIALS} annonce par la documentation
     * OpenAPI apparait desormais reellement dans le corps. Il etait auparavant
     * enveloppe dans une {@code java.lang.Exception} generique, que la chaine de
     * filtres traduisait en 401 sans corps exploitable.
     *
     * <p>Le meme libelle sert pour un compte inexistant et pour un mot de passe
     * faux : distinguer les deux reviendrait a dire a un attaquant quels
     * identifiants existent.
     */
    @ExceptionHandler({BadCredentialsException.class, UsernameNotFoundException.class})
    public ResponseEntity<Map<String, String>> handleIdentifiantsRefuses(Exception ex) {
        log.debug("Authentification refusee : {}", ex.getMessage());
        return build(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
    }

    /** Variable de chemin ou parametre de requete du mauvais type : 400. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeIncorrect(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST,
                "La valeur \"" + ex.getValue() + "\" n'est pas acceptable pour le parametre " + ex.getName() + ".");
    }

    /**
     * Contrainte de base violee : 409.
     *
     * <p>Les regles metier equivalentes sont deja verifiees en amont pour rendre
     * un message explicite ; ce traitement est le filet qui evite qu'une course
     * entre deux requetes concurrentes ne ressorte en 500.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleContrainteBase(DataIntegrityViolationException ex) {
        log.warn("Violation de contrainte en base", ex);
        return build(HttpStatus.CONFLICT,
                "L'operation viole une contrainte d'integrite : la donnee est deja presente ou encore referencee.");
    }

    /**
     * Filet de securite : toute exception non prevue sort en 500 JSON, jamais en
     * page HTML, et laisse une trace complete cote serveur.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleInattendue(Exception ex) {
        log.error("Erreur inattendue", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne du serveur.");
    }

    /**
     * Corps de requete refuse par Bean Validation : 400, en nommant chaque champ
     * fautif et la raison de son rejet.
     *
     * <p>Le corps par defaut enfouit le nom du champ dans une structure
     * {@code errors[]} : le client apprend qu'il a tort, pas ou.
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::decrire)
                .collect(Collectors.joining(" ; "));
        return corpsCommun(HttpStatus.BAD_REQUEST,
                details.isEmpty() ? "Corps de requete invalide." : details);
    }

    private String decrire(FieldError erreur) {
        return erreur.getField() + " : " + erreur.getDefaultMessage();
    }

    /**
     * JSON illisible, ou valeur d'un type incompatible avec le champ vise : 400.
     *
     * <p>Le message de Jackson est volontairement ecarte : il nomme les classes
     * Java du serveur, ce qui n'aide pas le client et renseigne un attaquant sur
     * l'implementation.
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        log.debug("Corps de requete illisible : {}", ex.getMessage());
        return corpsCommun(HttpStatus.BAD_REQUEST,
                "Corps de requete illisible : JSON malforme ou champ de type incorrect.");
    }

    /**
     * Toutes les autres exceptions de Spring MVC (415, 405, 404 sur une URL
     * inconnue…) gardent leur code et recoivent le corps commun.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex,
                                                             Object body,
                                                             HttpHeaders headers,
                                                             HttpStatusCode statusCode,
                                                             WebRequest request) {
        return corpsCommun(HttpStatus.valueOf(statusCode.value()), ex.getMessage());
    }

    private ResponseEntity<Object> corpsCommun(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(corps(status, message));
    }

    private ResponseEntity<Map<String, String>> build(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(corps(status, message));
    }

    private Map<String, String> corps(HttpStatus status, String message) {
        // LinkedHashMap et non HashMap : l'ordre des cles du JSON devient stable,
        // ce qui rend les reponses comparables d'un appel a l'autre.
        Map<String, String> body = new LinkedHashMap<>();
        body.put("status", String.valueOf(status.value()));
        body.put("message", message == null ? status.getReasonPhrase() : message);
        return body;
    }
}
