package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<ReservationResponseDTO> creerReservation(@Valid @RequestBody ReservationRequestDTO requestDTO) {
        Reservation reservation = reservationService.creerReservation(requestDTO.getLivreId(), requestDTO.getAdherentId());
        return ResponseEntity.status(201).body(ReservationResponseDTO.depuis(reservation));
    }

    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponseDTO> annulerReservation(@PathVariable Integer id) {
        Reservation reservation = reservationService.annulerReservation(id);
        return ResponseEntity.ok(ReservationResponseDTO.depuis(reservation));
    }

    @GetMapping
    public List<ReservationResponseDTO> listerReservations() {
    return reservationService.listerToutes().stream()
        .map(ReservationResponseDTO::depuis)
        .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponseDTO> getReservationById(@PathVariable Integer id) {
    Reservation reservation = reservationService.trouverParId(id);
    return ResponseEntity.ok(ReservationResponseDTO.depuis(reservation));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerReservation(@PathVariable Integer id) {
    reservationService.supprimer(id);
    return ResponseEntity.noContent().build();
    }
}