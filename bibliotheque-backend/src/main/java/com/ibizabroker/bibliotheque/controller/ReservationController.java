package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.exceptions.ApiErrorResponse;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Tag(name = "Reservation", description = "Gestion des réservations de livres")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    // ──────────────────────────────────────────────
    //  POST /api/reservations
    // ──────────────────────────────────────────────
    @PostMapping
    @Operation(summary = "Créer une réservation",
            description = "Crée une réservation pour un livre indisponible. Le client envoie uniquement livreId et adherentId. La date, l'expiration à 7 jours et le statut EN_ATTENTE sont calculés par le serveur.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "400", description = "livreId ou adherentId absent",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = {
                                    @ExampleObject(name = "livreId manquant", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Le champ 'livreId' est obligatoire\"}"),
                                    @ExampleObject(name = "adherentId manquant", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Le champ 'adherentId' est obligatoire\"}")
                            })),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent non trouvé",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = "{\"status\":404,\"error\":\"Not Found\",\"message\":\"Livre avec id 999 non trouvé\"}"))),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-01, RG-02 ou RG-03)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = {
                                    @ExampleObject(name = "RG-01", value = "{\"status\":409,\"error\":\"Conflict\",\"message\":\"RG-01 : On ne peut réserver qu'un livre indisponible.\"}"),
                                    @ExampleObject(name = "RG-02", value = "{\"status\":409,\"error\":\"Conflict\",\"message\":\"RG-02 : Une seule réservation active est autorisée sur le même livre.\"}"),
                                    @ExampleObject(name = "RG-03", value = "{\"status\":409,\"error\":\"Conflict\",\"message\":\"RG-03 : Le quota de 3 réservations actives est atteint.\"}")
                            }))
    })
    public ResponseEntity<ReservationResponse> createReservation(@Valid @RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.createReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ──────────────────────────────────────────────
    //  GET /api/reservations
    // ──────────────────────────────────────────────
    @GetMapping
    @Operation(summary = "Lister les réservations",
            description = "Retourne la liste de toutes les réservations. Filtrable par statut et/ou par identifiant adhérent.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réservations retournée",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ReservationResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Statut de réservation invalide",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Statut invalide. Valeurs autorisées : EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE\"}"))),
            @ApiResponse(responseCode = "404", description = "Adhérent filtré non trouvé",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = "{\"status\":404,\"error\":\"Not Found\",\"message\":\"Adhérent avec id 999 non trouvé\"}")))
    })
    public ResponseEntity<List<ReservationResponse>> listReservations(
            @Parameter(description = "Identifiant de l'adhérent à filtrer")
            @RequestParam(required = false) Integer adherentId,
            @Parameter(description = "Statut de la réservation (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) StatutReservation statut) {
        List<ReservationResponse> responses = reservationService.listReservations(adherentId, statut);
        return ResponseEntity.ok(responses);
    }

    // ──────────────────────────────────────────────
    //  GET /api/reservations/{id}
    // ──────────────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation",
            description = "Retourne les détails d'une réservation identifiée par son id.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation trouvée",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = "{\"status\":404,\"error\":\"Not Found\",\"message\":\"Réservation avec id 999 non trouvée\"}")))
    })
    public ResponseEntity<ReservationResponse> getReservationById(
            @Parameter(description = "Identifiant de la réservation", required = true)
            @PathVariable Integer id) {
        ReservationResponse response = reservationService.getReservationById(id);
        return ResponseEntity.ok(response);
    }

    // ──────────────────────────────────────────────
    //  PATCH /api/reservations/{id}/annuler
    // ──────────────────────────────────────────────
    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une réservation",
            description = "Annule une réservation. Seules les réservations au statut EN_ATTENTE ou DISPONIBLE peuvent être annulées (RG-05).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ReservationResponse.class))),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Annulation interdite — RG-05/RG-06",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = "{\"status\":409,\"error\":\"Conflict\",\"message\":\"RG-06 : Une réservation dans un état final ne peut plus changer d'état. RG-05 autorise uniquement EN_ATTENTE ou DISPONIBLE.\"}")))
    })
    public ResponseEntity<ReservationResponse> annulerReservation(
            @Parameter(description = "Identifiant de la réservation", required = true)
            @PathVariable Integer id) {
        ReservationResponse response = reservationService.annulerReservation(id);
        return ResponseEntity.ok(response);
    }

    // ──────────────────────────────────────────────
    //  DELETE /api/reservations/{id}
    // ──────────────────────────────────────────────
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation",
            description = "Supprime définitivement une réservation du système.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Réservation supprimée",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> deleteReservation(
            @Parameter(description = "Identifiant de la réservation", required = true)
            @PathVariable Integer id) {
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}
