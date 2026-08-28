package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationInputDTO;
import com.ibizabroker.bibliotheque.entity.ReservationOutputDTO;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * Contrôleur REST pour la gestion des réservations.
 * 
 * Ce contrôleur ne contient AUCUNE logique métier.
 * Il délègue uniquement au ReservationService.
 * 
 * Endpoints :
 * - POST /api/reservations : Créer une réservation (201)
 * - GET /api/reservations : Lister les réservations (200)
 * - GET /api/reservations/{id} : Consulter une réservation (200)
 * - PATCH /api/reservations/{id}/annuler : Annuler une réservation (200)
 * - DELETE /api/reservations/{id} : Supprimer une réservation (204)
 */
@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "API de gestion des réservations de livres")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    /**
     * Crée une nouvelle réservation.
     * 
     * Le client envoie uniquement livreId et adherentId.
     * Tout le reste est déterminé par le serveur (dates, statut).
     * 
     * @param inputDTO le DTO contenant livreId et adherentId (validé avec @Valid)
     * @return le DTO de sortie avec toutes les informations (201 Created)
     */
    @Operation(summary = "Créer une réservation",
               description = "Crée une nouvelle réservation pour un livre indisponible. " +
                           "Le client doit fournir uniquement livreId et adherentId. " +
                           "Tous les autres champs (dates, statut) sont calculés côté serveur.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", 
                     description = "Réservation créée avec succès",
                     content = @Content(schema = @Schema(implementation = ReservationOutputDTO.class))),
        @ApiResponse(responseCode = "400", 
                     description = "Champ manquant (livreId ou adherentId)",
                     content = @Content),
        @ApiResponse(responseCode = "404", 
                     description = "Livre ou adhérent introuvable",
                     content = @Content),
        @ApiResponse(responseCode = "409", 
                     description = "Règle de gestion violée (RG-01, RG-02 ou RG-03)",
                     content = @Content)
    })
    @PostMapping
    public ResponseEntity<ReservationOutputDTO> create(@Valid @RequestBody ReservationInputDTO inputDTO) {
        ReservationOutputDTO created = reservationService.create(inputDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    /**
     * Liste les réservations avec filtrage optionnel.
     * 
     * Filtres possibles :
     * - statut : filtrer par statut (EN_ATTENTE, DISPONIBLE, etc.)
     * - adherentId : filtrer par adhérent
     * 
     * @param statut filtre par statut (optionnel)
     * @param adherentId filtre par adhérent (optionnel)
     * @return la liste des réservations correspondantes (200 OK)
     */
    @Operation(summary = "Lister les réservations",
               description = "Retourne la liste de toutes les réservations. " +
                           "Filtrable par statut et/ou par adhérent via des paramètres optionnels.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", 
                     description = "Liste des réservations retournée",
                     content = @Content(schema = @Schema(implementation = ReservationOutputDTO.class)))
    })
    @GetMapping
    public ResponseEntity<List<ReservationOutputDTO>> list(
            @Parameter(description = "Filtrer par statut (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) String statut,
            @Parameter(description = "Filtrer par l'identifiant de l'adhérent")
            @RequestParam(required = false) Integer adherentId) {
        List<ReservationOutputDTO> reservations = reservationService.list(statut, adherentId);
        return ResponseEntity.ok(reservations);
    }

    /**
     * Consulte une réservation par son ID.
     * 
     * @param id l'identifiant de la réservation
     * @return le DTO de sortie avec toutes les informations (200 OK)
     */
    @Operation(summary = "Consulter une réservation",
               description = "Retourne les détails d'une réservation spécifique par son identifiant.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", 
                     description = "Réservation trouvée",
                     content = @Content(schema = @Schema(implementation = ReservationOutputDTO.class))),
        @ApiResponse(responseCode = "404", 
                     description = "Réservation introuvable",
                     content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<ReservationOutputDTO> getById(
            @Parameter(description = "Identifiant de la réservation", required = true)
            @PathVariable Integer id) {
        ReservationOutputDTO reservation = reservationService.getById(id);
        return ResponseEntity.ok(reservation);
    }

    /**
     * Annule une réservation (soft delete).
     * 
     * Change le statut en ANNULEE uniquement si le statut actuel
     * le permet (RG-05 : EN_ATTENTE ou DISPONIBLE).
     * 
     * @param id l'identifiant de la réservation à annuler
     * @return le DTO de sortie mis à jour (200 OK)
     */
    @Operation(summary = "Annuler une réservation",
               description = "Annule une réservation en changeant son statut en ANNULEE. " +
                           "Seules les réservations avec statut EN_ATTENTE ou DISPONIBLE peuvent être annulées (RG-05). " +
                           "Les statuts terminaux (ANNULEE, EXPIREE, HONOREE) ne peuvent plus changer (RG-06).")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", 
                     description = "Réservation annulée avec succès",
                     content = @Content(schema = @Schema(implementation = ReservationOutputDTO.class))),
        @ApiResponse(responseCode = "404", 
                     description = "Réservation introuvable",
                     content = @Content),
        @ApiResponse(responseCode = "409", 
                     description = "Règle de gestion violée (RG-05 ou RG-06)",
                     content = @Content)
    })
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationOutputDTO> annuler(
            @Parameter(description = "Identifiant de la réservation à annuler", required = true)
            @PathVariable Integer id) {
        ReservationOutputDTO updated = reservationService.annuler(id);
        return ResponseEntity.ok(updated);
    }

    /**
     * Supprime définitivement une réservation (hard delete).
     * 
     * @param id l'identifiant de la réservation à supprimer
     * @return réponse vide (204 No Content)
     */
    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Supprimer une réservation",
               description = "Supprime définitivement une réservation de la base de données. " +
                           "Cette opération est irréversible.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", 
                     description = "Réservation supprimée avec succès"),
        @ApiResponse(responseCode = "404", 
                     description = "Réservation introuvable",
                     content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Identifiant de la réservation à supprimer", required = true)
            @PathVariable Integer id) {
        reservationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
