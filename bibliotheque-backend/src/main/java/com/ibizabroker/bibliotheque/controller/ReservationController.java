package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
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

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin("http://localhost:4200/")
@Tag(name = "Reservation", description = "Gestion des réservations de livres")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    // ==================== POST /api/reservations ====================

    @PostMapping
    @Operation(summary = "Créer une réservation", description = "Crée une nouvelle réservation pour un livre indisponible. Le statut initial est EN_ATTENTE. Les dates sont générées côté serveur.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides (livreId ou adherentId manquant)",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent non trouvé",
                    content = @Content),
            @ApiResponse(responseCode = "409", description = "Règle métier violée (RG-01, RG-02, RG-03)",
                    content = @Content)
    })
    public ResponseEntity<ReservationResponse> createReservation(
            @Valid @RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.createReservation(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // ==================== GET /api/reservations ====================

    @GetMapping
    @Operation(summary = "Lister les réservations", description = "Liste toutes les réservations avec filtres optionnels par statut et/ou adhérent.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des réservations retournée",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "404", description = "Adhérent non trouvé (si adherentId fourni)",
                    content = @Content)
    })
    public ResponseEntity<List<ReservationResponse>> getAllReservations(
            @Parameter(description = "Filtrer par statut (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) String statut,
            @Parameter(description = "Filtrer par identifiant adhérent")
            @RequestParam(required = false) Integer adherentId) {
        List<ReservationResponse> reservations = reservationService.getAllReservations(statut, adherentId);
        return ResponseEntity.ok(reservations);
    }

    // ==================== GET /api/reservations/{id} ====================

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation", description = "Récupère les détails d'une réservation par son identifiant.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation trouvée",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content)
    })
    public ResponseEntity<ReservationResponse> getReservationById(
            @Parameter(description = "Identifiant de la réservation") @PathVariable Integer id) {
        ReservationResponse response = reservationService.getReservationById(id);
        return ResponseEntity.ok(response);
    }

    // ==================== PATCH /api/reservations/{id}/annuler ====================

    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une réservation", description = "Annule une réservation dont le statut est EN_ATTENTE ou DISPONIBLE. Le statut passe à ANNULEE.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès",
                    content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content),
            @ApiResponse(responseCode = "409", description = "Annulation interdite (RG-05, RG-06)",
                    content = @Content)
    })
    public ResponseEntity<ReservationResponse> annulerReservation(
            @Parameter(description = "Identifiant de la réservation à annuler") @PathVariable Integer id) {
        ReservationResponse response = reservationService.annulerReservation(id);
        return ResponseEntity.ok(response);
    }

    // ==================== DELETE /api/reservations/{id} ====================

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation", description = "Supprime définitivement une réservation.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Réservation supprimée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content)
    })
    public ResponseEntity<Void> deleteReservation(
            @Parameter(description = "Identifiant de la réservation à supprimer") @PathVariable Integer id) {
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}
