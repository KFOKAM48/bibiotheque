package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationEnum;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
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

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservations", description = "Gestion des reservations de livres")
public class ReservationController {
    @Autowired
    private ReservationService reservationService;

    @Operation(summary = "Creer une reservation",
            description = "Le client n'envoie que livreId et adherentId. " +
                    "dateReservation, dateExpiration et statut sont determines par le serveur.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reservation creee"),
            @ApiResponse(responseCode = "400", description = "livreId ou adherentId manquant/invalide"),
            @ApiResponse(responseCode = "404", description = "Livre ou adherent introuvable"),
            @ApiResponse(responseCode = "409", description = "Regle de gestion violee (RG-01, RG-02 ou RG-03)")
    })
    @PostMapping
    public ResponseEntity<ReservationResponse> creerReservation(@Valid @RequestBody ReservationRequest dto) {
        ReservationResponse creee = reservationService.creerReservation(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creee);
    }

    @Operation(summary = "Lister les reservations",
            description = "Filtrable par statut et/ou par adherent via les parametres de requete.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des reservations")
    })
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> listerReservations(
            @Parameter(description = "Filtre par statut (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) ReservationEnum statut,
            @Parameter(description = "Filtre par identifiant d'adherent")
            @RequestParam(required = false) Integer adherentId) {
        return ResponseEntity.ok(reservationService.listerReservations(statut, adherentId));
    }

    @Operation(summary = "Consulter une reservation par son id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservation trouvee"),
            @ApiResponse(responseCode = "404", description = "Reservation introuvable")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> consulterReservation(@PathVariable Long id) {
        return ResponseEntity.ok(reservationService.consulterReservation(id));
    }

    @Operation(summary = "Annuler une reservation",
            description = "Autorise uniquement si le statut est EN_ATTENTE ou DISPONIBLE (RG-05).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservation annulee"),
            @ApiResponse(responseCode = "404", description = "Reservation introuvable"),
            @ApiResponse(responseCode = "409", description = "RG-05 violee : statut non annulable")
    })
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponse> annulerReservation(@PathVariable Long id) {
        return ResponseEntity.ok(reservationService.annulerReservation(id));
    }

    @Operation(summary = "Supprimer une reservation")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Reservation supprimee"),
            @ApiResponse(responseCode = "404", description = "Reservation introuvable")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerReservation(@PathVariable Long id) {
        reservationService.supprimerReservation(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "[Bonus] Lister les reservations expirees")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des reservations au statut EXPIREE")
    })
    @GetMapping("/expirees")
    public ResponseEntity<List<ReservationResponse>> listerReservationsExpirees() {
        return ResponseEntity.ok(reservationService.listerReservationsExpirees());
    }

}
