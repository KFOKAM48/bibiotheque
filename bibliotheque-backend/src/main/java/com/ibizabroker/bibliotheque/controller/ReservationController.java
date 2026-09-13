package com.ibizabroker.bibliotheque.controller;


import com.ibizabroker.bibliotheque.entity.ReservationEnum;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.service.AuthenticatedUserService;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservations", description = "Gestion des reservations de livres")
public class ReservationController {
    @Autowired
    private ReservationService reservationService;

    @Autowired
    private AuthenticatedUserService authenticatedUserService;

    @Operation(summary = "Creer une reservation",
            description = "Le client n'envoie que livreId et adherentId. " +
                    "dateReservation, dateExpiration et statut sont determines par le serveur. " +
                    "Pour un ADHERENT, adherentId envoye dans le corps est ignore et remplace par " +
                    "l'identite issue du token (RS-04) : il ne peut reserver que pour lui-meme. " +
                    "Un BIBLIOTHECAIRE peut reserver pour n'importe quel adherent.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reservation creee"),
            @ApiResponse(responseCode = "400", description = "livreId ou adherentId manquant/invalide"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "404", description = "Livre ou adherent introuvable"),
            @ApiResponse(responseCode = "409", description = "Regle de gestion violee (RG-01, RG-02 ou RG-03)")
    })
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public ResponseEntity<ReservationResponse> creerReservation(@Valid @RequestBody ReservationRequest dto) {
        if (!authenticatedUserService.isBibliothecaire()) {
            // RS-04 : l'identite du createur vient du token, jamais du corps de la requete.
            Users moi = authenticatedUserService.getCurrentUser();
            dto.setAdherentId(moi.getUserId());
        }
        ReservationResponse creee = reservationService.creerReservation(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creee);
    }

    @Operation(summary = "Lister les reservations",
            description = "Un ADHERENT ne recoit que ses propres reservations, quel que soit le " +
                    "parametre adherentId fourni (RS-05). Un BIBLIOTHECAIRE voit tout et peut filtrer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des reservations"),
            @ApiResponse(responseCode = "401", description = "Authentification requise")
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> listerReservations(
            @Parameter(description = "Filtre par statut (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) ReservationEnum statut,
            @Parameter(description = "Filtre par identifiant d'adherent (ignore pour un ADHERENT)")
            @RequestParam(required = false) Integer adherentId) {
        Integer filtreAdherentId = adherentId;
        if (!authenticatedUserService.isBibliothecaire()) {
            // RS-05 : le filtre adherentId ne peut jamais etre autre chose que l'identite du token.
            filtreAdherentId = authenticatedUserService.getCurrentUser().getUserId();
        }
        return ResponseEntity.ok(reservationService.listerReservations(statut, filtreAdherentId));
    }

    @Operation(summary = "Consulter une reservation par son id",
            description = "Un ADHERENT ne peut consulter que sa propre reservation (RS-03).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservation trouvee"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Reservation d'un autre adherent"),
            @ApiResponse(responseCode = "404", description = "Reservation introuvable")
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> consulterReservation(@PathVariable Long id) {
        ReservationResponse reservation = reservationService.consulterReservation(id);
        verifierProprietaireOuBibliothecaire(reservation.getAdherentId());
        return ResponseEntity.ok(reservation);
    }

    @Operation(summary = "Annuler une reservation",
            description = "Autorise uniquement si le statut est EN_ATTENTE ou DISPONIBLE (RG-05). " +
                    "Un ADHERENT ne peut annuler que sa propre reservation (RS-03).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reservation annulee"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Reservation d'un autre adherent"),
            @ApiResponse(responseCode = "404", description = "Reservation introuvable"),
            @ApiResponse(responseCode = "409", description = "RG-05 violee : statut non annulable")
    })
    @PreAuthorize("isAuthenticated()")
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationResponse> annulerReservation(@PathVariable Long id) {
        // On verifie la propriete AVANT toute mutation, pour ne jamais annuler
        // la reservation d'un tiers meme si l'exception est levee ensuite.
        ReservationResponse reservationActuelle = reservationService.consulterReservation(id);
        verifierProprietaireOuBibliothecaire(reservationActuelle.getAdherentId());
        return ResponseEntity.ok(reservationService.annulerReservation(id));
    }

    @Operation(summary = "Supprimer une reservation",
            description = "Reserve au BIBLIOTHECAIRE et a Admin (acces symetrique et complet sur les reservations).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Reservation supprimee"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Reserve au BIBLIOTHECAIRE ou a Admin"),
            @ApiResponse(responseCode = "404", description = "Reservation introuvable")
    })
    @PreAuthorize("hasAnyRole('Admin','BIBLIOTHECAIRE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerReservation(@PathVariable Long id) {
        reservationService.supprimerReservation(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "[Bonus] Lister les reservations expirees",
            description = "Reserve au BIBLIOTHECAIRE et a Admin (vue transverse sur tous les adherents).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des reservations au statut EXPIREE"),
            @ApiResponse(responseCode = "401", description = "Authentification requise"),
            @ApiResponse(responseCode = "403", description = "Reserve au BIBLIOTHECAIRE ou a Admin")
    })
    @PreAuthorize("hasAnyRole('Admin','BIBLIOTHECAIRE')")
    @GetMapping("/expirees")
    public ResponseEntity<List<ReservationResponse>> listerReservationsExpirees() {
        return ResponseEntity.ok(reservationService.listerReservationsExpirees());
    }

    /**
     * RS-03 : un ADHERENT ne peut acceder/agir que sur ses propres reservations.
     * Un BIBLIOTHECAIRE n'a aucune restriction de propriete.
     */
    private void verifierProprietaireOuBibliothecaire(Integer adherentIdDeLaReservation) {
        if (authenticatedUserService.isBibliothecaire()) {
            return;
        }
        Users moi = authenticatedUserService.getCurrentUser();
        if (!moi.getUserId().equals(adherentIdDeLaReservation)) {
            throw new AccessDeniedException(
                    "RS-03 violee : cette reservation appartient a un autre adherent.");
        }
    }


}
