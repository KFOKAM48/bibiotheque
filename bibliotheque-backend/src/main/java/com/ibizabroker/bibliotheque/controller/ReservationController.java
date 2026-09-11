package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.enums.StatusReservation;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @Operation(summary = "Créer une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée"),
            @ApiResponse(responseCode = "400", description = "livreId ou adherentId manquant"),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent introuvable"),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée")
    })
    @PostMapping
    public ResponseEntity<ReservationResponseDTO> creerReservation(
            @RequestBody ReservationRequestDTO requestDTO,
            Authentication authentication) {
        ReservationResponseDTO created = reservationService.creerReservation(
                requestDTO,
                authentication.getName(),
                estBibliothecaire(authentication));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Lister les réservations, filtrable par statut et par adhérent")
    @ApiResponse(responseCode = "200", description = "Liste des réservations")
    @GetMapping
    public List<ReservationResponseDTO> listerReservations(
            @RequestParam(required = false) StatusReservation statut,
            @RequestParam(required = false) Integer adherentId,
            Authentication authentication) {
        return reservationService.listerReservations(
                statut,
                adherentId,
                authentication.getName(),
                estBibliothecaire(authentication));
    }

    @Operation(summary = "Lister les réservations expirées")
    @ApiResponse(responseCode = "200", description = "Liste des réservations au statut EXPIREE")
    @GetMapping("/expirees")
    public List<ReservationResponseDTO> listerReservationsExpirees(Authentication authentication) {
        return reservationService.listerReservationsExpirees(
                authentication.getName(),
                estBibliothecaire(authentication));
    }

    @Operation(summary = "Consulter une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    @GetMapping("/{id}")
    public ReservationResponseDTO consulterReservation(
            @PathVariable Integer id,
            Authentication authentication) {
        return reservationService.consulter(
                id,
                authentication.getName(),
                estBibliothecaire(authentication));
    }

    @Operation(summary = "Annuler une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation annulée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "La réservation ne peut plus être annulée")
    })
    @PatchMapping("/{id}/annuler")
    public ReservationResponseDTO annulerReservation(
            @PathVariable Integer id,
            Authentication authentication) {
        return reservationService.annuler(
                id,
                authentication.getName(),
                estBibliothecaire(authentication));
    }

    @Operation(summary = "Supprimer une réservation")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('BIBLIOTHECAIRE')")
    public ResponseEntity<Void> supprimerReservation(@PathVariable Integer id) {
        reservationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    private boolean estBibliothecaire(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_BIBLIOTHECAIRE".equals(authority.getAuthority()));
    }
}
