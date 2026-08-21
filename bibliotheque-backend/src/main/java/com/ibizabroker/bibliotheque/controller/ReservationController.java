package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDto;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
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

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservations", description = "Reservation d'un livre indisponible par un adherent")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @Operation(summary = "Creer une reservation",
            description = "Le client n'envoie que livreId et adherentId, tout le reste est determine par le serveur.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reservation creee"),
            @ApiResponse(responseCode = "400", description = "livreId ou adherentId manquant"),
            @ApiResponse(responseCode = "404", description = "Livre ou adherent inconnu"),
            @ApiResponse(responseCode = "409", description = "Regle de gestion enfreinte (RG-01, RG-02 ou RG-03)")
    })
    @PostMapping
    public ResponseEntity<ReservationResponseDto> createReservation(
            @Valid @RequestBody ReservationRequestDto request) {
        ReservationResponseDto reservation = reservationService.createReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(reservation);
    }

    @Operation(summary = "Lister les reservations",
            description = "Filtrable par statut et par adherent. Les deux filtres sont optionnels et combinables.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des reservations")
    })
    @GetMapping
    public ResponseEntity<List<ReservationResponseDto>> getReservations(
            @Parameter(description = "Statut recherche") @RequestParam(required = false) ReservationStatus statut,
            @Parameter(description = "Identifiant de l'adherent") @RequestParam(required = false) Integer adherentId) {
        return ResponseEntity.ok(reservationService.getReservations(statut, adherentId));
    }

    @Operation(summary = "Consulter une reservation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservation trouvee"),
            @ApiResponse(responseCode = "404", description = "Reservation inconnue")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponseDto> getReservationById(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.getReservationById(id));
    }

    @Operation(summary = "Annuler une reservation",
            description = "Seule une reservation EN_ATTENTE ou DISPONIBLE peut etre annulee (RG-05).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservation annulee"),
            @ApiResponse(responseCode = "404", description = "Reservation inconnue"),
            @ApiResponse(responseCode = "409", description = "Regle de gestion enfreinte (RG-05)")
    })
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponseDto> cancelReservation(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.cancelReservation(id));
    }

    @Operation(summary = "Supprimer une reservation")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Reservation supprimee"),
            @ApiResponse(responseCode = "404", description = "Reservation inconnue")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id) {
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}
