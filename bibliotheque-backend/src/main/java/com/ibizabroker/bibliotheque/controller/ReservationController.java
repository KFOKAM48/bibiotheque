package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.CreateReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    /**
     * POST /api/reservations — Créer une réservation
     */
    @PostMapping
    public ResponseEntity<ReservationResponse> create(@RequestBody CreateReservationRequest request) {
        ReservationResponse response = reservationService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/reservations — Lister, filtrable par statut et par adhérent
     */
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> findAll(
            @RequestParam(required = false) ReservationStatus statut,
            @RequestParam(required = false) Integer adherentId) {
        List<ReservationResponse> reservations = reservationService.findAll(statut, adherentId);
        return ResponseEntity.ok(reservations);
    }

    /**
     * GET /api/reservations/{id} — Consulter
     */
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> findById(@PathVariable Integer id) {
        ReservationResponse response = reservationService.findById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * PATCH /api/reservations/{id}/annuler — Annuler
     */
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponse> annuler(@PathVariable Integer id) {
        ReservationResponse response = reservationService.annuler(id);
        return ResponseEntity.ok(response);
    }

    /**
     * DELETE /api/reservations/{id} — Supprimer
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Integer id) {
        reservationService.delete(id);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Réservation avec l'id " + id + " supprimée avec succès.");
        response.put("deleted", Boolean.TRUE);
        return ResponseEntity.ok(response);
    }
}
