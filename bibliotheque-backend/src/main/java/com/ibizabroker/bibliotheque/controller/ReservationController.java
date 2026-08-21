package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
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
@Tag(name = "Réservations", description = "Gestion des réservations de livres")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @PostMapping
    @Operation(summary = "Créer une réservation", description = "Crée une nouvelle réservation pour un livre indisponible. Le client envoie livreId et adherentId.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Champs obligatoires manquants (livreId ou adherentId)"),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent introuvable"),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-01, RG-02, RG-03)")
    })
    public ResponseEntity<ReservationResponse> creer(@RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.creer(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Lister les réservations", description = "Liste toutes les réservations, filtrable par statut et par adhérent.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste retournée avec succès")
    })
    public ResponseEntity<List<ReservationResponse>> lister(
            @RequestParam(required = false) Integer adherentId,
            @RequestParam(required = false) ReservationStatut statut) {
        // Bonus : passer automatiquement en EXPIREE les réservations périmées
        reservationService.marquerExpirees();
        List<ReservationResponse> reservations = reservationService.lister(adherentId, statut);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/expirees")
    @Operation(summary = "Lister les réservations expirées", description = "Retourne toutes les réservations dont la date d'expiration est dépassée.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des réservations expirées")
    })
    public ResponseEntity<List<ReservationResponse>> listerExpirees() {
        List<ReservationResponse> reservations = reservationService.listerExpirees();
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation", description = "Retourne les détails d'une réservation par son identifiant.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    public ResponseEntity<ReservationResponse> consulter(@PathVariable Integer id) {
        ReservationResponse response = reservationService.consulter(id);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une réservation", description = "Annule une réservation dont le statut est EN_ATTENTE ou DISPONIBLE.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "Annulation impossible (statut non compatible)")
    })
    public ResponseEntity<ReservationResponse> annuler(@PathVariable Integer id) {
        ReservationResponse response = reservationService.annuler(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation", description = "Supprime définitivement une réservation.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        reservationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
