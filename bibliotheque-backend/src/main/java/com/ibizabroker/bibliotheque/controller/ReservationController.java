package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservation", description = "Gestion des réservations de livres")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    // ──────────────────────────────────────────────
    //  POST /api/reservations
    // ──────────────────────────────────────────────
    @PostMapping
    @Operation(summary = "Créer une réservation",
            description = "Crée une nouvelle réservation pour un livre indisponible. Le client n'envoie que bookId et adherentId. Tout le reste est calculé côté serveur.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Requête invalide — bookId ou adherentId manquant",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent non trouvé",
                    content = @Content),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-01, RG-02 ou RG-03)",
                    content = @Content)
    })
    public ResponseEntity<ReservationResponse> createReservation(@RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.createReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ──────────────────────────────────────────────
    //  GET /api/reservations
    // ──────────────────────────────────────────────
    @GetMapping
    @Operation(summary = "Lister les réservations",
            description = "Retourne la liste de toutes les réservations. Filtrable par statut et/ou par identifiant adhérent.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réservations retournée",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    })
    public ResponseEntity<List<ReservationResponse>> listReservations(
            @Parameter(description = "Identifiant de l'adhérent à filtrer")
            @RequestParam(required = false) Integer adherentId,
            @Parameter(description = "Statut de la réservation (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) StatutReservation statut) {
        List<ReservationResponse> responses = reservationService.listReservations(adherentId, statut);
        return ResponseEntity.ok(responses);
    }

    // ──────────────────────────────────────────────
    //  GET /api/reservations/expirees
    // ──────────────────────────────────────────────
    @GetMapping("/expirees")
    @Operation(summary = "Lister les réservations expirées",
            description = "Retourne toutes les réservations dont la date d'expiration est dépassée. Le statut est automatiquement mis à jour en EXPIREE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réservations expirées",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    })
    public ResponseEntity<List<ReservationResponse>> listExpiredReservations() {
        List<ReservationResponse> responses = reservationService.listExpiredReservations();
        return ResponseEntity.ok(responses);
    }

    // ──────────────────────────────────────────────
    //  GET /api/reservations/{id}
    // ──────────────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation",
            description = "Retourne les détails d'une réservation identifiée par son id.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation trouvée",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content)
    })
    public ResponseEntity<ReservationResponse> getReservationById(@PathVariable Integer id) {
        ReservationResponse response = reservationService.getReservationById(id);
        return ResponseEntity.ok(response);
    }

    // ──────────────────────────────────────────────
    //  PATCH /api/reservations/{id}/annuler
    // ──────────────────────────────────────────────
    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une réservation",
            description = "Annule une réservation. Seules les réservations au statut EN_ATTENTE ou DISPONIBLE peuvent être annulées (RG-05).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content),
            @ApiResponse(responseCode = "409", description = "Statut incompatible — RG-05 violée",
                    content = @Content)
    })
    public ResponseEntity<ReservationResponse> annulerReservation(@PathVariable Integer id) {
        ReservationResponse response = reservationService.annulerReservation(id);
        return ResponseEntity.ok(response);
    }

    // ──────────────────────────────────────────────
    //  DELETE /api/reservations/{id}
    // ──────────────────────────────────────────────
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation",
            description = "Supprime définitivement une réservation du système.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Réservation supprimée",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content)
    })
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id) {
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}
