package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dto.ReservationCreateDTO;
import com.ibizabroker.bibliotheque.dto.ReservationDTO;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @PreAuthorize("hasAnyRole('Admin','User')")
    @PostMapping
    public ResponseEntity<ReservationDTO> creer(@RequestBody ReservationCreateDTO dto) {
        ReservationDTO cree = reservationService.creer(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(cree);
    }

    @PreAuthorize("hasAnyRole('Admin','User')")
    @GetMapping
    public ResponseEntity<List<ReservationDTO>> lister(
            @RequestParam(required = false) StatutReservation statut,
            @RequestParam(required = false) Integer adherentId) {
        return ResponseEntity.ok(reservationService.lister(statut, adherentId));
    }

    @PreAuthorize("hasAnyRole('Admin','User')")
    @GetMapping("/{id}")
    public ResponseEntity<ReservationDTO> consulter(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.consulter(id));
    }

    @PreAuthorize("hasAnyRole('Admin','User')")
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationDTO> annuler(@PathVariable Integer id) {
        return ResponseEntity.ok(reservationService.annuler(id));
    }

    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        reservationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }


}