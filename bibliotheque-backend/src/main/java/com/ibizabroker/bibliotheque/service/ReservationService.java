package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final List<StatutReservation> STATUTS_ACTIFS = Arrays.asList(
            StatutReservation.EN_ATTENTE,
            StatutReservation.DISPONIBLE
    );

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    // ──────────────────────────────────────────────────
    //  POST /api/reservations — Créer une réservation
    // ──────────────────────────────────────────────────
    @Transactional
    public ReservationResponse createReservation(ReservationRequest request) {
        // ── Vérification existence (404) ──
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + request.getLivreId() + " non trouvé"));

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec id " + request.getAdherentId() + " non trouvé"));

        // ── RG-01 : réserver uniquement un livre indisponible ──
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01 : On ne peut réserver qu'un livre indisponible. Le livre \""
                    + livre.getBookName() + "\" est encore disponible ("
                    + livre.getNoOfCopies() + " exemplaire(s)).");
        }

        // ── RG-02 : une seule réservation active par livre par adhérent ──
        List<Reservation> existantes = reservationRepository
                .findByAdherentUserIdAndLivreBookIdAndStatutIn(
                        request.getAdherentId(),
                        request.getLivreId(),
                        STATUTS_ACTIFS
                );
        if (!existantes.isEmpty()) {
            throw new ConflictException("RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur le même livre.");
        }

        // ── RG-03 : max 3 réservations actives ──
        long actives = reservationRepository.countByAdherentUserIdAndStatutIn(
                request.getAdherentId(),
                STATUTS_ACTIFS
        );
        if (actives >= 3) {
            throw new ConflictException("RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.");
        }

        // ── Création ──
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(new Date());
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        // ── RG-04 : dateExpiration = dateReservation + 7 jours ──
        Calendar cal = Calendar.getInstance();
        cal.setTime(reservation.getDateReservation());
        cal.add(Calendar.DATE, 7);
        reservation.setDateExpiration(cal.getTime());

        reservation = reservationRepository.save(reservation);
        return toResponse(reservation);
    }

    // ──────────────────────────────────────────────────
    //  GET /api/reservations — Lister
    // ──────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<ReservationResponse> listReservations(Integer adherentId, StatutReservation statut) {
        List<Reservation> reservations;

        if (adherentId != null) {
            usersRepository.findById(adherentId)
                    .orElseThrow(() -> new NotFoundException("Adhérent avec id " + adherentId + " non trouvé"));
        }

        if (adherentId != null && statut != null) {
            reservations = reservationRepository.findByAdherentUserIdAndStatut(adherentId, statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else {
            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ──────────────────────────────────────────────────
    //  GET /api/reservations/{id} — Consulter
    // ──────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public ReservationResponse getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " non trouvée"));
        return toResponse(reservation);
    }

    // ──────────────────────────────────────────────────
    //  PATCH /api/reservations/{id}/annuler — Annuler
    // ──────────────────────────────────────────────────
    @Transactional
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " non trouvée"));

        // ── RG-05 et RG-06 : seuls les états actifs peuvent être annulés ──
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.DISPONIBLE) {
            throw new ConflictException("RG-06 : Une réservation au statut " + reservation.getStatut()
                    + " est dans un état final et ne peut plus changer d'état. "
                    + "RG-05 autorise l'annulation uniquement pour EN_ATTENTE ou DISPONIBLE.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        reservation = reservationRepository.save(reservation);
        return toResponse(reservation);
    }

    // ──────────────────────────────────────────────────
    //  DELETE /api/reservations/{id} — Supprimer
    // ──────────────────────────────────────────────────
    @Transactional
    public void deleteReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " non trouvée"));
        reservationRepository.delete(reservation);
    }

    // ═══════════════════════════════════════════════════
    //  Helpers — Conversion Entity ↔ DTO
    // ═══════════════════════════════════════════════════

    private ReservationResponse toResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setId(reservation.getId());
        response.setLivreId(reservation.getLivre().getBookId());
        response.setLivreTitre(reservation.getLivre().getBookName());
        response.setAdherentId(reservation.getAdherent().getUserId());
        response.setAdherentNom(reservation.getAdherent().getName());
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());
        return response;
    }
}
