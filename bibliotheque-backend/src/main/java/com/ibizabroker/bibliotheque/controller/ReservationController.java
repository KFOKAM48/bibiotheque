package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.service.ReservationService;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@Api(tags = "Réservations")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    /**
     * Créer une réservation
     */
    @ApiOperation("Créer une réservation")
    @ApiResponses({
            @ApiResponse(code = 201, message = "Réservation créée"),
            @ApiResponse(code = 400, message = "Requête invalide"),
            @ApiResponse(code = 404, message = "Livre ou adhérent introuvable"),
            @ApiResponse(code = 409, message = "Règle de gestion violée")
    })
    @PostMapping
    public ResponseEntity<ReservationResponseDTO> createReservation(
            @Valid @RequestBody ReservationRequestDTO request) {

        ReservationResponseDTO reservation =
                reservationService.createReservation(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(reservation);
    }

    /**
     * Lister les réservations avec filtres optionnels
     */
    @ApiOperation("Lister les réservations")
    @ApiResponses({
            @ApiResponse(code = 200, message = "Liste des réservations")
    })
    @GetMapping
    public ResponseEntity<List<ReservationResponseDTO>> getReservations(
            @RequestParam(required = false) ReservationStatus statut,
            @RequestParam(required = false) Integer adherentId) {

        return ResponseEntity.ok(
                reservationService.getReservations(statut, adherentId)
        );
    }

    /**
     * Consulter une réservation par son identifiant
     */
    @ApiOperation("Consulter une réservation")
    @ApiResponses({
            @ApiResponse(code = 200, message = "Réservation trouvée"),
            @ApiResponse(code = 404, message = "Réservation introuvable")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponseDTO> getReservationById(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                reservationService.getReservationById(id)
        );
    }

    /**
     * Annuler une réservation
     */
    @ApiOperation("Annuler une réservation")
    @ApiResponses({
            @ApiResponse(code = 200, message = "Réservation annulée"),
            @ApiResponse(code = 404, message = "Réservation introuvable"),
            @ApiResponse(code = 409, message = "Annulation interdite par une règle de gestion")
    })
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponseDTO> cancelReservation(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                reservationService.cancelReservation(id)
        );
    }

    /**
     * Supprimer une réservation
     */
    @ApiOperation("Supprimer une réservation")
    @ApiResponses({
            @ApiResponse(code = 204, message = "Réservation supprimée"),
            @ApiResponse(code = 404, message = "Réservation introuvable")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReservation(
            @PathVariable Integer id) {

        reservationService.deleteReservation(id);

        return ResponseEntity.noContent().build();
    }
}