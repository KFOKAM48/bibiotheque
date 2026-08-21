package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.BadRequestException;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    // ──────────────────────────────────────────────────
    //  POST /api/reservations — Créer une réservation
    // ──────────────────────────────────────────────────
    public ReservationResponse createReservation(ReservationRequest request) {

        // ── Validation 400 ──
        if (request.getBookId() == null && request.getAdherentId() == null) {
            throw new BadRequestException("bookId et adherentId sont obligatoires");
        }
        if (request.getBookId() == null) {
            throw new BadRequestException("Le champ 'bookId' est obligatoire");
        }
        if (request.getAdherentId() == null) {
            throw new BadRequestException("Le champ 'adherentId' est obligatoire");
        }

        // ── Vérification existence (404) ──
        Books book = booksRepository.findById(request.getBookId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + request.getBookId() + " non trouvé"));

        Users user = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec id " + request.getAdherentId() + " non trouvé"));

        // ── RG-01 : réserver uniquement un livre indisponible ──
        if (book.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01 : On ne peut réserver qu'un livre indisponible. Le livre \"" + book.getBookName() + "\" est encore disponible (" + book.getNoOfCopies() + " exemplaire(s)).");
        }

        List<StatutReservation> statutsActifs = Arrays.asList(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);

        // ── RG-02 : une seule réservation active par livre par adhérent ──
        List<Reservation> existantes = reservationRepository
                .findByUserIdAndBookIdAndStatutIn(request.getAdherentId(), request.getBookId(), statutsActifs);
        if (!existantes.isEmpty()) {
            throw new ConflictException("RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur le même livre.");
        }

        // ── RG-03 : max 3 réservations actives ──
        long actives = reservationRepository.countByUserIdAndStatutIn(request.getAdherentId(), statutsActifs);
        if (actives >= 3) {
            throw new ConflictException("RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.");
        }

        // ── Création ──
        Reservation reservation = new Reservation();
        reservation.setBookId(request.getBookId());
        reservation.setUserId(request.getAdherentId());
        reservation.setDateReservation(new Date());
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        // ── RG-04 : dateExpiration = dateReservation + 7 jours ──
        Calendar cal = Calendar.getInstance();
        cal.setTime(reservation.getDateReservation());
        cal.add(Calendar.DATE, 7);
        reservation.setDateExpiration(cal.getTime());

        reservation = reservationRepository.save(reservation);
        return toResponse(reservation, book, user);
    }

    // ──────────────────────────────────────────────────
    //  GET /api/reservations — Lister
    // ──────────────────────────────────────────────────
    public List<ReservationResponse> listReservations(Integer userId, StatutReservation statut) {
        // Mettre à jour les réservations expirées avant de lister
        expireAllExpired();

        List<Reservation> reservations;

        if (userId != null && statut != null) {
            reservations = reservationRepository.findByUserIdAndStatut(userId, statut);
        } else if (userId != null) {
            reservations = reservationRepository.findByUserId(userId);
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
    //  GET /api/reservations/expirees — Lister expirées
    // ──────────────────────────────────────────────────
    public List<ReservationResponse> listExpiredReservations() {
        // D'abord, expirer les réservations dépassées
        expireAllExpired();

        List<Reservation> reservations = reservationRepository.findByStatut(StatutReservation.EXPIREE);
        return reservations.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ──────────────────────────────────────────────────
    //  Expiration automatique des réservations dépassées
    // ──────────────────────────────────────────────────
    public void expireAllExpired() {
        List<Reservation> toExpire = reservationRepository.findReservationsToExpire(new Date());
        for (Reservation r : toExpire) {
            r.setStatut(StatutReservation.EXPIREE);
            reservationRepository.save(r);
        }
    }

    // ──────────────────────────────────────────────────
    //  GET /api/reservations/{id} — Consulter
    // ──────────────────────────────────────────────────
    public ReservationResponse getReservationById(Integer id) {
        // Mettre à jour les réservations expirées avant de consulter
        expireAllExpired();

        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " non trouvée"));
        return toResponse(reservation);
    }

    // ──────────────────────────────────────────────────
    //  PATCH /api/reservations/{id}/annuler — Annuler
    // ──────────────────────────────────────────────────
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " non trouvée"));

        // ── RG-05 : annulation uniquement si EN_ATTENTE ou DISPONIBLE ──
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.DISPONIBLE) {
            throw new ConflictException("RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE. Statut actuel : " + reservation.getStatut());
        }

        // ── RG-06 : état final (ANNULEE, EXPIREE, HONOREE) ne peut plus changer ──
        // Couvert implicitement par RG-05 ci-dessus

        reservation.setStatut(StatutReservation.ANNULEE);
        reservation = reservationRepository.save(reservation);
        return toResponse(reservation);
    }

    // ──────────────────────────────────────────────────
    //  DELETE /api/reservations/{id} — Supprimer
    // ──────────────────────────────────────────────────
    public void deleteReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " non trouvée"));
        reservationRepository.delete(reservation);
    }

    // ═══════════════════════════════════════════════════
    //  Helpers — Conversion Entity ↔ DTO
    // ═══════════════════════════════════════════════════

    private ReservationResponse toResponse(Reservation reservation) {
        Books book = booksRepository.findById(reservation.getBookId()).orElse(null);
        Users user = usersRepository.findById(reservation.getUserId()).orElse(null);
        return toResponse(reservation, book, user);
    }

    private ReservationResponse toResponse(Reservation reservation, Books book, Users user) {
        ReservationResponse response = new ReservationResponse();
        response.setReservationId(reservation.getReservationId());
        response.setBookId(reservation.getBookId());
        response.setBookName(book != null ? book.getBookName() : "N/A");
        response.setUserId(reservation.getUserId());
        response.setUserName(user != null ? user.getName() : "N/A");
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());
        return response;
    }
}
