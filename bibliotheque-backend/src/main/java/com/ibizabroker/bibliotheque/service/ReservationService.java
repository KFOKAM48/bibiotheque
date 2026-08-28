package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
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

    /**
     * Crée une réservation.
     * - RG-01 : on ne peut réserver qu'un livre indisponible (noOfCopies == 0)
     * - RG-02 : un adhérent ne peut avoir qu'une seule réservation active sur un même livre
     * - RG-03 : un adhérent ne peut pas dépasser 3 réservations actives simultanées
     * - RG-04 : dateExpiration = dateReservation + 7 jours
     */
    public ReservationResponse createReservation(ReservationRequest request) {
        if (request.getLivreId() == null) {
            throw new IllegalArgumentException("Champ 'livreId' manquant.");
        }
        if (request.getAdherentId() == null) {
            throw new IllegalArgumentException("Champ 'adherentId' manquant.");
        }

        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec l'id " + request.getLivreId() + " introuvable."));

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Utilisateur avec l'id " + request.getAdherentId() + " introuvable."));

        // RG-01 : On ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() > 0) {
            throw new BusinessRuleException("RG-01 : Ce livre est disponible, réservation refusée.");
        }

        // RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        List<Reservation> existingReservations = reservationRepository.findByLivreBookId(request.getLivreId());
        boolean hasActiveReservationForBook = existingReservations.stream()
                .anyMatch(r -> r.getAdherent().getUserId().equals(request.getAdherentId())
                        && (r.getStatut() == ReservationStatut.EN_ATTENTE || r.getStatut() == ReservationStatut.DISPONIBLE));
        if (hasActiveReservationForBook) {
            throw new BusinessRuleException("RG-02 : Vous avez déjà une réservation active pour ce livre.");
        }

        // RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        List<ReservationStatut> activeStatuts = Arrays.asList(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);
        long activeCount = reservationRepository.countByAdherentUserIdAndStatutIn(request.getAdherentId(), activeStatuts);
        if (activeCount >= 3) {
            throw new BusinessRuleException("RG-03 : Limite de 3 réservations actives atteinte.");
        }

        // RG-04 : dateExpiration = dateReservation + 7 jours
        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        cal.add(Calendar.DATE, 7);
        Date expiration = cal.getTime();

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(now);
        reservation.setDateExpiration(expiration);
        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * Lister toutes les réservations, filtrable par statut et par adhérent.
     */
    public List<ReservationResponse> listReservations(ReservationStatut statut, Integer adherentId) {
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
     * Consulter une réservation par son id.
     */
    public ReservationResponse getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        return toResponse(reservation);
    }

    /**
     * Annuler une réservation.
     * - RG-05 : On ne peut annuler que si le statut est EN_ATTENTE ou DISPONIBLE
     * - RG-06 : Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état
     */
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));

        // RG-06 : Une réservation terminée ne peut plus changer d'état
        if (reservation.getStatut() == ReservationStatut.ANNULEE
                || reservation.getStatut() == ReservationStatut.EXPIREE
                || reservation.getStatut() == ReservationStatut.HONOREE) {
            throw new BusinessRuleException("RG-06 : Une réservation " + reservation.getStatut() + " ne peut plus changer d'état.");
        }

        // RG-05 : On ne peut annuler que si le statut est EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != ReservationStatut.EN_ATTENTE
                && reservation.getStatut() != ReservationStatut.DISPONIBLE) {
            throw new BusinessRuleException("RG-05 : On ne peut annuler qu'une réservation EN_ATTENTE ou DISPONIBLE.");
        }

        reservation.setStatut(ReservationStatut.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * Supprimer une réservation.
     */
    public void deleteReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }

    /**
     * Convertit une entité Reservation en ReservationResponse (DTO de sortie).
     */
    private ReservationResponse toResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setReservationId(reservation.getReservationId());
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
