package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.CompteurReservationsDto;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDto;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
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

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "Réservation d'un livre indisponible par un adhérent")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @Operation(summary = "Créer une réservation",
            description = "Le client n'envoie que livreId et adherentId, tout le reste est déterminé par le serveur.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée"),
            @ApiResponse(responseCode = "400", description = "livreId ou adherentId manquant", content = @Content),
            @ApiResponse(responseCode = "403", description = "Réservation demandée pour un autre adhérent", content = @Content),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent inconnu", content = @Content),
            @ApiResponse(responseCode = "409", description = "Règle de gestion enfreinte (RG-01, RG-02, RG-03)", content = @Content)
    })
    @PostMapping
    public ResponseEntity<ReservationResponseDto> createReservation(@Valid @RequestBody ReservationRequestDto reservationDetails) {
        ReservationResponseDto reservation = reservationService.createReservation(reservationDetails);
        return ResponseEntity.status(HttpStatus.CREATED).body(reservation);
    }

    @Operation(summary = "Lister les réservations",
            description = "Filtrable par statut et par adhérent. Hors administrateur, la liste est "
                    + "systématiquement restreinte aux réservations de l'adhérent connecté.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réservations")
    })
    @GetMapping
    public ResponseEntity<List<ReservationResponseDto>> getAllReservations(
            @RequestParam(required = false) StatutReservation statut,
            @RequestParam(required = false) Integer adherentId) {
        return ResponseEntity.ok(reservationService.getAllReservations(statut, adherentId));
    }

    @Operation(summary = "Compter les réservations actives par adhérent",
            description = "Un compteur par adhérent, rapporté au quota de la RG-03. "
                    + "Hors administrateur, seul le compteur de l'adhérent connecté est renvoyé.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compteurs de réservations actives")
    })
    @GetMapping("/compteurs")
    public ResponseEntity<List<CompteurReservationsDto>> getCompteursReservationsActives() {
        return ResponseEntity.ok(reservationService.getCompteursReservationsActives());
    }

    @Operation(summary = "Lister les réservations expirées")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réservations au statut EXPIREE")
    })
    @GetMapping("/expirees")
    public ResponseEntity<List<ReservationResponseDto>> getExpiredReservations() {
        return ResponseEntity.ok(reservationService.getExpiredReservations());
    }

    @Operation(summary = "Consulter une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "La réservation demandée"),
            @ApiResponse(responseCode = "403", description = "Réservation d'un autre adhérent", content = @Content),
            @ApiResponse(responseCode = "404", description = "Réservation inconnue", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponseDto> getReservationById(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.getReservationById(id));
    }

    @Operation(summary = "Annuler une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation annulée"),
            @ApiResponse(responseCode = "403", description = "Réservation d'un autre adhérent", content = @Content),
            @ApiResponse(responseCode = "404", description = "Réservation inconnue", content = @Content),
            @ApiResponse(responseCode = "409", description = "Règle de gestion enfreinte (RG-05, RG-06)", content = @Content)
    })
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponseDto> cancelReservation(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.cancelReservation(id));
    }

    @Operation(summary = "Supprimer une réservation", description = "Réservé à l'administrateur.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
            @ApiResponse(responseCode = "403", description = "Suppression réservée à l'administrateur", content = @Content),
            @ApiResponse(responseCode = "404", description = "Réservation inconnue", content = @Content)
    })
    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id) {
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}
