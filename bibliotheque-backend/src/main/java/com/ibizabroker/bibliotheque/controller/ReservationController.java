package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.annotations.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "http://localhost:4200", allowedHeaders = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE, RequestMethod.OPTIONS})
@RequestMapping("/api/reservations")
@Api(tags = "Réservations", description = "Gestion des réservations de livres")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @ApiOperation(value = "Créer une réservation", notes = "Crée une nouvelle réservation pour un livre indisponible")
    @ApiResponses(value = {
            @ApiResponse(code = 201, message = "Réservation créée avec succès"),
            @ApiResponse(code = 400, message = "Requête invalide (livreId ou adherentId manquant)"),
            @ApiResponse(code = 404, message = "Livre ou adhérent non trouvé"),
            @ApiResponse(code = 409, message = "Règle de gestion violée (RG-01, RG-02 ou RG-03)")
    })
    public ResponseEntity<?> creerReservation(@RequestBody ReservationRequestDTO request) {
        try {
            ReservationResponseDTO response = reservationService.creerReservation(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    @GetMapping
    @ApiOperation(value = "Lister les réservations", notes = "Liste toutes les réservations avec filtres optionnels")
    @ApiResponses(value = {
            @ApiResponse(code = 200, message = "Liste des réservations récupérée avec succès")
    })
    public List<ReservationResponseDTO> listerReservations(
            @ApiParam(value = "Filtrer par statut (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) String statut,
            @ApiParam(value = "Filtrer par ID de l'adhérent")
            @RequestParam(required = false) Integer adherentId) {
        return reservationService.listerReservations(statut, adherentId);
    }

    @GetMapping("/{id}")
    @ApiOperation(value = "Consulter une réservation", notes = "Récupère les détails d'une réservation par son ID")
    @ApiResponses(value = {
            @ApiResponse(code = 200, message = "Réservation trouvée"),
            @ApiResponse(code = 404, message = "Réservation non trouvée")
    })
    public ReservationResponseDTO getReservationById(@ApiParam(value = "ID de la réservation") @PathVariable Integer id) {
        return reservationService.getReservationById(id);
    }

    @PatchMapping("/{id}/annuler")
    @ApiOperation(value = "Annuler une réservation", notes = "Annule une réservation si son statut est EN_ATTENTE ou DISPONIBLE")
    @ApiResponses(value = {
            @ApiResponse(code = 200, message = "Réservation annulée avec succès"),
            @ApiResponse(code = 404, message = "Réservation non trouvée"),
            @ApiResponse(code = 409, message = "Règle de gestion violée (RG-05 ou RG-06)")
    })
    public ResponseEntity<?> annulerReservation(@ApiParam(value = "ID de la réservation") @PathVariable Integer id) {
        try {
            ReservationResponseDTO response = reservationService.annulerReservation(id);
            return ResponseEntity.ok(response);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @ApiOperation(value = "Supprimer une réservation", notes = "Supprime définitivement une réservation")
    @ApiResponses(value = {
            @ApiResponse(code = 204, message = "Réservation supprimée avec succès"),
            @ApiResponse(code = 404, message = "Réservation non trouvée")
    })
    public ResponseEntity<Void> supprimerReservation(@ApiParam(value = "ID de la réservation") @PathVariable Integer id) {
        reservationService.supprimerReservation(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}