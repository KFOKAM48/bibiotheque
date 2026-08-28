package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.configuration.AppelantCourant;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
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
@Tag(name = "Réservations", description = "CRUD des réservations de livres.")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private AppelantCourant appelant;

    @PostMapping
    @Operation(summary = "Créer une réservation", description = "Crée une nouvelle réservation. Le client envoie seulement livreId et adherentId. " +
            "Tout le reste (dates, statut) est déterminé par le serveur.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Champ livreId ou adherentId manquant"),
            @ApiResponse(responseCode = "404", description = "Livre ou utilisateur introuvable"),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-01, RG-02, RG-03)")
    })
    public ResponseEntity<ReservationResponse> createReservation(@RequestBody ReservationRequest request) {
        // adherentId nul passe : c'est au service de repondre 400, pas ici 403.
        if (request != null) {
            appelant.exigerDAgirPour(request.getAdherentId());
        }
        ReservationResponse response = reservationService.createReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Lister les réservations", description = "Liste toutes les réservations. Filtrable par statut et par adhérent via query params.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste retournée avec succès")
    })
    public ResponseEntity<List<ReservationResponse>> listReservations(
            @RequestParam(required = false) ReservationStatut statut,
            @RequestParam(required = false) Integer adherentId) {
        // Un adherent ne voit que les siennes, meme sans preciser de filtre.
        List<ReservationResponse> reservations =
                reservationService.listReservations(statut, appelant.restreindreAuxSiens(adherentId));
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation", description = "Retourne les détails d'une réservation par son identifiant.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    public ResponseEntity<ReservationResponse> getReservationById(@PathVariable Integer id) {
        ReservationResponse response = reservationService.getReservationById(id);
        appelant.exigerDAgirPour(response.getAdherentId());
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une réservation", description = "Annule une réservation dont le statut est EN_ATTENTE ou DISPONIBLE.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "Réservation ne peut pas être annulée (RG-05, RG-06)")
    })
    public ResponseEntity<ReservationResponse> annulerReservation(@PathVariable Integer id) {
        // Le 404 d'une reservation inexistante prime sur le 403 : inutile de
        // reveler qu'un identifiant existe a qui n'y a pas droit.
        appelant.exigerDAgirPour(reservationService.getReservationById(id).getAdherentId());
        ReservationResponse response = reservationService.annulerReservation(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation", description = "Supprime définitivement une réservation.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Réservation supprimée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id) {
        appelant.exigerDAgirPour(reservationService.getReservationById(id).getAdherentId());
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}