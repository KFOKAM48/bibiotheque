package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.enums.StatutReservation;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Sécurité du module réservation.
 * RS-01 : sans token, l'entry point renvoie 401 (endpoints retirés du permitAll).
 * RS-02 : les droits fins sont posés ici et dans le service.
 * Rôles : ADHERENT = ROLE_User, BIBLIOTHECAIRE = ROLE_Admin.
 */
@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;


    // BIBLIOTHECAIRE crée pour n'importe qui ; ADHERENT pour lui-même
    // (le service force l'identité du token, RS-04).
    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @PostMapping
    public ResponseEntity<ReservationResponse> creerReservation(@RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.creerReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    // RS-05 : la liste d'un ADHERENT est filtrée à ses réservations dans le service.
    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> listerReservations(
            @RequestParam(required = false) StatutReservation statut,
            @RequestParam(required = false) Integer adherentId) {
        List<ReservationResponse> reservations = reservationService.listerReservations(statut, adherentId);
        return ResponseEntity.ok(reservations);
    }


    // RS-03 : la propriété est vérifiée dans le service.
    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> consulterReservation(@PathVariable Integer id) {
        ReservationResponse response = reservationService.consulterReservation(id);
        return ResponseEntity.ok(response);
    }


    // RS-03 : la propriété est vérifiée dans le service.
    @PreAuthorize("hasAnyRole('User', 'Admin')")
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponse> annulerReservation(@PathVariable Integer id) {
        ReservationResponse response = reservationService.annulerReservation(id);
        return ResponseEntity.ok(response);
    }


    // RS-02 : la suppression est réservée au BIBLIOTHECAIRE —
    // un ADHERENT reçoit 403 avant même d'atteindre le service.
    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerReservation(@PathVariable Integer id) {
        reservationService.supprimerReservation(id);
        return ResponseEntity.noContent().build();
    }
}
