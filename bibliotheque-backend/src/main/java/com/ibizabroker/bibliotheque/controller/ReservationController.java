package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.service.ReservationAccessService;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Contrôleur du module Réservation.
 * Aucune logique métier : tout est délégué à ReservationService.
 */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;
    private final ReservationAccessService reservationAccessService;

    public ReservationController(ReservationService reservationService,
                                 ReservationAccessService reservationAccessService) {
        this.reservationService = reservationService;
        this.reservationAccessService = reservationAccessService;
    }

    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @Operation(summary = "Créer une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée"),
            @ApiResponse(responseCode = "400", description = "Champ obligatoire manquant"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Création au nom d'un autre adhérent"),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent inconnu"),
            @ApiResponse(responseCode = "409", description = "Règle métier violée")
    })
    @PostMapping
    public ResponseEntity<ReservationResponse> createReservation(@RequestBody ReservationRequest request,
                                                                 Authentication authentication) {
        reservationAccessService.assertCanCreateFor(request.getAdherentId(), authentication);
        if (!reservationAccessService.isBibliothecaire(authentication)) {
            request.setAdherentId(reservationAccessService.currentUserId(authentication));
        }
        ReservationResponse created = reservationService.createReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @Operation(summary = "Lister les réservations autorisées")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Rôle insuffisant")
    })
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> getAllReservations(
            @RequestParam(required = false) ReservationStatut statut,
            @RequestParam(required = false) Integer adherentId,
            Authentication authentication) {
        if (!reservationAccessService.isBibliothecaire(authentication)) {
            adherentId = reservationAccessService.currentUserId(authentication);
        }
        return ResponseEntity.ok(reservationService.getAllReservations(statut, adherentId));
    }

    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @Operation(summary = "Consulter une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation retournée"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Réservation d'un autre adhérent"),
            @ApiResponse(responseCode = "404", description = "Réservation inconnue")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> getReservation(@PathVariable Integer id,
                                                              Authentication authentication) {
        reservationAccessService.assertOwnerOrBibliothecaire(id, authentication);
        return ResponseEntity.ok(reservationService.getReservation(id));
    }

    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @Operation(summary = "Annuler une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation annulée"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Réservation d'un autre adhérent"),
            @ApiResponse(responseCode = "404", description = "Réservation inconnue"),
            @ApiResponse(responseCode = "409", description = "Statut incompatible")
    })
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponse> annulerReservation(@PathVariable Integer id,
                                                                  Authentication authentication) {
        reservationAccessService.assertOwnerOrBibliothecaire(id, authentication);
        return ResponseEntity.ok(reservationService.annulerReservation(id));
    }

    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/{id}/disponible")
    public ResponseEntity<ReservationResponse> passerDisponible(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.passerDisponible(id));
    }

    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/{id}/honorer")
    public ResponseEntity<ReservationResponse> honorer(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.honorer(id));
    }

    @PreAuthorize("hasRole('Admin')")
    @Operation(summary = "Supprimer une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Action réservée au bibliothécaire"),
            @ApiResponse(responseCode = "404", description = "Réservation inconnue")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id) {
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}
