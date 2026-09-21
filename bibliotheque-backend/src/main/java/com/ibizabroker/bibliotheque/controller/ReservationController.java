package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ForbiddenException;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "Gestion des réservations de livres (sécurisée)")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private UsersRepository usersRepository;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADHERENT','BIBLIOTHECAIRE')")
    public ResponseEntity<ReservationResponse> creer(@RequestBody ReservationRequest request) {
        // RS-04 : pour un ADHERENT, l'identité vient du token, jamais du corps de la requête.
        if (!estBibliothecaire()) {
            request.setAdherentId(utilisateurCourant().getUserId());
        }
        ReservationResponse response = reservationService.creer(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADHERENT','BIBLIOTHECAIRE')")
    public ResponseEntity<List<ReservationResponse>> lister(
            @RequestParam(required = false) Integer adherentId,
            @RequestParam(required = false) ReservationStatut statut) {
        reservationService.marquerExpirees();
        // RS-05 : un ADHERENT ne voit que ses propres réservations.
        Integer adherentFiltre = estBibliothecaire() ? adherentId : utilisateurCourant().getUserId();
        List<ReservationResponse> reservations = reservationService.lister(adherentFiltre, statut);
        return ResponseEntity.ok(reservations);
    }

    @GetMapping("/expirees")
    @PreAuthorize("hasAnyRole('ADHERENT','BIBLIOTHECAIRE')")
    public ResponseEntity<List<ReservationResponse>> listerExpirees() {
        // RS-05 : un ADHERENT ne voit que ses propres réservations expirées.
        return ResponseEntity.ok(reservationService.listerExpirees(
                estBibliothecaire() ? null : utilisateurCourant().getUserId()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADHERENT','BIBLIOTHECAIRE')")
    public ResponseEntity<ReservationResponse> consulter(@PathVariable Integer id) {
        verifierAcces(id);
        ReservationResponse response = reservationService.consulter(id);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyRole('ADHERENT','BIBLIOTHECAIRE')")
    public ResponseEntity<ReservationResponse> annuler(@PathVariable Integer id) {
        verifierAcces(id);
        ReservationResponse response = reservationService.annuler(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('BIBLIOTHECAIRE')")
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        reservationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    private void verifierAcces(Integer reservationId) {
        if (estBibliothecaire()) {
            return;
        }
        Integer idCourant = utilisateurCourant().getUserId();
        ReservationResponse reservation = reservationService.consulter(reservationId);
        if (!idCourant.equals(reservation.getAdherentId())) {
            throw new ForbiddenException("Accès refusé (RS-03) : cette réservation ne vous appartient pas.");
        }
    }

    private boolean estBibliothecaire() {
        return utilisateurCourant().getRole().stream()
                .anyMatch(role -> "BIBLIOTHECAIRE".equalsIgnoreCase(role.getRoleName()));
    }

    private Users utilisateurCourant() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserDetails) {
            username = ((UserDetails) authentication.getPrincipal()).getUsername();
        }
        if (username == null) {
            throw new ForbiddenException("Authentification requise pour cet endpoint.");
        }
        return usersRepository.findByUsername(username)
                .orElseThrow(() -> new ForbiddenException("Adhérent introuvable."));
    }
}
