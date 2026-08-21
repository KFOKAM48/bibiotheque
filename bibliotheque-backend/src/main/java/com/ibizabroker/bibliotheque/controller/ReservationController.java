package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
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

    /**
     * POST /api/reservations — Créer une réservation
     * Le client n'envoie que livreId et adherentId.
     * Tout le reste est déterminé par le serveur.
     *
     * Codes retour : 201 (créé), 400 (champs manquants), 404 (livre/adhérent introuvable),
     *               409 (règle de gestion violée)
     */
    @PostMapping
    @Operation(summary = "Créer une réservation",
               description = "Crée une nouvelle réservation pour un livre indisponible. " +
                             "Le client fournit livreId et adherentId uniquement.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Champs livreId ou adherentId manquants"),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent introuvable"),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-01, RG-02 ou RG-03)")
    })
    public ResponseEntity<ReservationResponse> creerReservation(
            @RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.creerReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/reservations — Lister les réservations
     * Filtrable par statut et par adhérent.
     *
     * Codes retour : 200 (liste des réservations)
     */
    @GetMapping
    @Operation(summary = "Lister les réservations",
               description = "Retourne la liste des réservations, filtrable par statut et/ou par adhérent.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des réservations retournée")
    })
    public ResponseEntity<List<ReservationResponse>> listerReservations(
            @RequestParam(required = false) Integer adherentId,
            @RequestParam(required = false) StatutReservation statut) {
        List<ReservationResponse> reservations = reservationService.listerReservations(adherentId, statut);
        return ResponseEntity.ok(reservations);
    }

    /**
     * GET /api/reservations/{id} — Consulter une réservation
     *
     * Codes retour : 200 (réservation trouvée), 404 (réservation introuvable)
     */
    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation",
               description = "Retourne les détails d'une réservation par son identifiant.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    public ResponseEntity<ReservationResponse> consulterReservation(@PathVariable Integer id) {
        ReservationResponse response = reservationService.consulterReservation(id);
        return ResponseEntity.ok(response);
    }

    /**
     * PATCH /api/reservations/{id}/annuler — Annuler une réservation
     *
     * Codes retour : 200 (annulée), 404 (réservation introuvable),
     *               409 (statut non annulable — RG-05, RG-06)
     */
    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une réservation",
               description = "Annule une réservation dont le statut est EN_ATTENTE ou DISPONIBLE.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "Statut non annulable (RG-05 ou RG-06)")
    })
    public ResponseEntity<ReservationResponse> annulerReservation(@PathVariable Integer id) {
        ReservationResponse response = reservationService.annulerReservation(id);
        return ResponseEntity.ok(response);
    }

    /**
     * DELETE /api/reservations/{id} — Supprimer une réservation
     *
     * Codes retour : 204 (supprimée), 404 (réservation introuvable)
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation",
               description = "Supprime définitivement une réservation.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    public ResponseEntity<Void> supprimerReservation(@PathVariable Integer id) {
        reservationService.supprimerReservation(id);
        return ResponseEntity.noContent().build();
    }
}
