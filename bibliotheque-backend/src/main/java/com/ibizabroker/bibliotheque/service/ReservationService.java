package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.CreateReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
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

    // RG-04: dateExpiration = dateReservation + 7 jours
    private static final int EXPIRATION_DAYS = 7;
    // RG-03: max 3 réservations actives simultanées
    private static final int MAX_ACTIVE_RESERVATIONS = 3;

    private static final List<ReservationStatus> ACTIVE_STATUSES = Arrays.asList(
            ReservationStatus.EN_ATTENTE, ReservationStatus.DISPONIBLE);

    /**
     * POST /api/reservations — Créer une réservation
     */
    public ReservationResponse create(CreateReservationRequest request) {
        // Validation des champs obligatoires
        if (request.getLivreId() == null && request.getAdherentId() == null) {
            throw new ConflictException("Champs manquants : livreId et adherentId sont obligatoires.");
        }
        if (request.getLivreId() == null) {
            throw new ConflictException("Champ manquant : livreId est obligatoire.");
        }
        if (request.getAdherentId() == null) {
            throw new ConflictException("Champ manquant : adherentId est obligatoire.");
        }

        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec l'id " + request.getLivreId() + " introuvable."));

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Utilisateur avec l'id " + request.getAdherentId() + " introuvable."));

        // RG-01: On ne peut réserver qu'un livre indisponible (noOfCopies == 0)
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01 : On ne peut réserver qu'un livre indisponible. Le livre \"" + livre.getBookName() + "\" est disponible (" + livre.getNoOfCopies() + " exemplaire(s)).");
        }

        // RG-02: Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        List<Reservation> existingActiveOnBook = reservationRepository
                .findByAdherentUserIdAndLivreBookIdAndStatutIn(
                        adherent.getUserId(), livre.getBookId(), ACTIVE_STATUSES);
        if (!existingActiveOnBook.isEmpty()) {
            throw new ConflictException("RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre.");
        }

        // RG-03: Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long activeCount = reservationRepository
                .countByAdherentUserIdAndStatutIn(adherent.getUserId(), ACTIVE_STATUSES);
        if (activeCount >= MAX_ACTIVE_RESERVATIONS) {
            throw new ConflictException("RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.");
        }

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(new Date());

        // RG-04: dateExpiration = dateReservation + 7 jours
        Calendar cal = Calendar.getInstance();
        cal.setTime(reservation.getDateReservation());
        cal.add(Calendar.DATE, EXPIRATION_DAYS);
        reservation.setDateExpiration(cal.getTime());

        reservation.setStatut(ReservationStatus.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * GET /api/reservations — Lister, filtrable par statut et par adhérent
     */
    public List<ReservationResponse> findAll(ReservationStatus statut, Integer adherentId) {
        List<Reservation> reservations;

        if (statut != null && adherentId != null) {
            reservations = reservationRepository.findByAdherentUserIdAndStatut(adherentId, statut);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * GET /api/reservations/{id} — Consulter
     */
    public ReservationResponse findById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        return toResponse(reservation);
    }

    /**
     * PATCH /api/reservations/{id}/annuler — Annuler
     */
    public ReservationResponse annuler(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));

        // RG-06: Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état
        if (reservation.getStatut() == ReservationStatus.ANNULEE
                || reservation.getStatut() == ReservationStatus.EXPIREE
                || reservation.getStatut() == ReservationStatus.HONOREE) {
            throw new ConflictException("RG-06 : Une réservation " + reservation.getStatut() + " ne peut plus changer d'état.");
        }

        // RG-05: Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != ReservationStatus.EN_ATTENTE
                && reservation.getStatut() != ReservationStatus.DISPONIBLE) {
            throw new ConflictException("RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE.");
        }

        reservation.setStatut(ReservationStatus.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * DELETE /api/reservations/{id} — Supprimer
     */
    public void delete(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }

    /**
     * Convertit une entité Reservation en DTO de réponse.
     */
    private ReservationResponse toResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setId(reservation.getId());
        response.setLivreId(reservation.getLivre().getBookId());
        response.setLivreNom(reservation.getLivre().getBookName());
        response.setAdherentId(reservation.getAdherent().getUserId());
        response.setAdherentNom(reservation.getAdherent().getName());
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());
        return response;
    }
}
