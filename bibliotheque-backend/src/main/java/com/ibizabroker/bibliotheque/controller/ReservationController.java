package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.entity.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Réservations", description = "Gestion des réservations de livres")
@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @Operation(summary = "Créer une réservation", description = "Crée une nouvelle réservation. Le client envoie uniquement livreId et adherentId.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Champs requis manquants"),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent introuvable"),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-01, RG-02, RG-03)")
    })
    @PostMapping
    public ResponseEntity<ReservationResponseDTO> creerReservation(@RequestBody ReservationRequestDTO dto) {
        ReservationResponseDTO response = reservationService.creerReservation(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Lister les réservations", description = "Liste toutes les réservations. Filtrable par statut et/ou adhérent.")
    @GetMapping
    public ResponseEntity<List<ReservationResponseDTO>> listerReservations(
            @Parameter(description = "ID de l'adhérent pour filtrer") @RequestParam(required = false) Integer adherentId,
            @Parameter(description = "Statut pour filtrer") @RequestParam(required = false) ReservationStatut statut) {
        List<ReservationResponseDTO> reservations = reservationService.listerReservations(adherentId, statut);
        return ResponseEntity.ok(reservations);
    }

    @Operation(summary = "Consulter une réservation", description = "Retourne les détails d'une réservation par son ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponseDTO> consulterReservation(@PathVariable Integer id) {
        ReservationResponseDTO response = reservationService.consulterReservation(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Annuler une réservation", description = "Annule une réservation. Seules les réservations EN_ATTENTE ou DISPONIBLE peuvent être annulées.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "Réservation ne peut plus être annulée (RG-05, RG-06)")
    })
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponseDTO> annulerReservation(@PathVariable Integer id) {
        ReservationResponseDTO response = reservationService.annulerReservation(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Supprimer une réservation", description = "Supprime définitivement une réservation.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerReservation(@PathVariable Integer id) {
        reservationService.supprimerReservation(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Lister les réservations expirées", description = "Retourne toutes les réservations dont le statut est EXPIREE.")
    @GetMapping("/expirees")
    public ResponseEntity<List<ReservationResponseDTO>> listerReservationsExpirees() {
        List<ReservationResponseDTO> reservations = reservationService.listerReservationsExpirees();
        return ResponseEntity.ok(reservations);
    }

    @Operation(summary = "Expirer les réservations dépassées", description = "Passe automatiquement en EXPIREE toutes les réservations EN_ATTENTE ou DISPONIBLE dont la date d'expiration est dépassée.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Nombre de réservations expirées")
    })
    @PostMapping("/expirer")
    public ResponseEntity<Map<String, Object>> expirerReservationsPassees() {
        int count = reservationService.expirerReservationsPassees();
        return ResponseEntity.ok(Map.of(
                "message", count + " réservation(s) expirée(s) traitée(s)",
                "nombreExpirées", count
        ));
    }
}
