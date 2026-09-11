package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @PostMapping
    @PreAuthorize("hasAnyRole('User','Admin')")
    public ResponseEntity<ReservationResponseDTO> creerReservation(@Valid @RequestBody ReservationRequestDTO requestDTO, Authentication authentication) {
        Integer adherentId = reservationService.resoudreAdherentId(authentication, requestDTO.getAdherentId());
        Reservation reservation = reservationService.creerReservation(requestDTO.getLivreId(), adherentId);
        return ResponseEntity.status(201).body(ReservationResponseDTO.depuis(reservation));
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyRole('User','Admin')")
    public ResponseEntity<ReservationResponseDTO> annulerReservation(@PathVariable Integer id, Authentication authentication) {
        Reservation reservation = reservationService.annulerReservationSecurise(id, authentication);
        return ResponseEntity.ok(ReservationResponseDTO.depuis(reservation));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('User','Admin')")
    public List<ReservationResponseDTO> listerReservations(Authentication authentication) {
        return reservationService.listerSecurise(authentication).stream()
            .map(ReservationResponseDTO::depuis)
            .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('User','Admin')")
    public ResponseEntity<ReservationResponseDTO> getReservationById(@PathVariable Integer id, Authentication authentication) {
        Reservation reservation = reservationService.trouverParIdSecurise(id, authentication);
        return ResponseEntity.ok(ReservationResponseDTO.depuis(reservation));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<Void> supprimerReservation(@PathVariable Integer id) {
        reservationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}