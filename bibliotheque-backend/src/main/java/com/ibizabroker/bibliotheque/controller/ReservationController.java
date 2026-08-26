package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    /**
     * POST /api/reservations — Créer une réservation
     * Succès : 201 | Erreurs : 400, 404, 409
     */
    @PostMapping
    public ResponseEntity<ReservationResponse> creer(@RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.creer(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * GET /api/reservations — Lister, filtrable par statut et par adhérent
     * Succès : 200
     */
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> lister(
            @RequestParam(required = false) ReservationStatut statut,
            @RequestParam(required = false) Integer adherentId) {
        List<ReservationResponse> reservations = reservationService.lister(statut, adherentId);
        return new ResponseEntity<>(reservations, HttpStatus.OK);
    }

    /**
     * GET /api/reservations/{id} — Consulter
     * Succès : 200 | Erreurs : 404
     */
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> consulter(@PathVariable Integer id) {
        ReservationResponse response = reservationService.consulter(id);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * PATCH /api/reservations/{id}/annuler — Annuler
     * Succès : 200 | Erreurs : 404, 409
     */
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponse> annuler(@PathVariable Integer id) {
        ReservationResponse response = reservationService.annuler(id);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * DELETE /api/reservations/{id} — Supprimer
     * Succès : 204 | Erreurs : 404
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        reservationService.supprimer(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
