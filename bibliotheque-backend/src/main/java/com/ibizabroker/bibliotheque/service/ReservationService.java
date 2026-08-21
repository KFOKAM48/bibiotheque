package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    /** Une réservation est active si son statut est EN_ATTENTE ou DISPONIBLE. */
    private static final List<ReservationStatut> STATUTS_ACTIFS =
            Arrays.asList(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);

    /** RG-03 : nombre maximum de réservations actives simultanées par adhérent. */
    private static final long MAX_RESERVATIONS_ACTIVES = 3;

    /** RG-04 : durée de validité d'une réservation, en jours. */
    private static final int DUREE_VALIDITE_JOURS = 7;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    /**
     * Créer une réservation.
     * - Validation : livreId et adherentId sont obligatoires (400)
     * - RG-01 : on ne peut réserver qu'un livre indisponible
     * - RG-02 : une seule réservation active par adhérent et par livre
     * - RG-03 : 3 réservations actives simultanées maximum par adhérent
     * - RG-04 : dateExpiration = dateReservation + 7 jours
     */
    public ReservationResponse createReservation(ReservationRequest request) {
        if (request == null || request.getLivreId() == null) {
            throw new IllegalArgumentException("Le champ livreId est obligatoire.");
        }
        if (request.getAdherentId() == null) {
            throw new IllegalArgumentException("Le champ adherentId est obligatoire.");
        }

        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + request.getLivreId() + " introuvable."));

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Utilisateur avec l'id " + request.getAdherentId() + " introuvable."));

        // RG-01 : on ne peut réserver qu'un livre indisponible.
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new BusinessRuleException("RG-01 : le livre \"" + livre.getBookName()
                    + "\" est disponible, il ne peut pas être réservé.");
        }

        // RG-02 : une seule réservation active de cet adhérent sur ce livre.
        boolean dejaReserve = reservationRepository
                .findByAdherentUserId(adherent.getUserId()).stream()
                .anyMatch(r -> STATUTS_ACTIFS.contains(r.getStatut())
                        && r.getLivre().getBookId().equals(livre.getBookId()));
        if (dejaReserve) {
            throw new BusinessRuleException("RG-02 : cet adhérent a déjà une réservation active sur ce livre.");
        }

        // RG-03 : maximum 3 réservations actives simultanées.
        long actives = reservationRepository
                .countByAdherentUserIdAndStatutIn(adherent.getUserId(), STATUTS_ACTIFS);
        if (actives >= MAX_RESERVATIONS_ACTIVES) {
            throw new BusinessRuleException("RG-03 : cet adhérent a déjà "
                    + MAX_RESERVATIONS_ACTIVES + " réservations actives, la limite est atteinte.");
        }

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);

        // Dates déterminées par le serveur, jamais fournies par le client.
        Date maintenant = new Date();
        reservation.setDateReservation(maintenant);

        // RG-04 : dateExpiration = dateReservation + 7 jours.
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(maintenant);
        calendar.add(Calendar.DAY_OF_MONTH, DUREE_VALIDITE_JOURS);
        reservation.setDateExpiration(calendar.getTime());

        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        return toResponse(reservationRepository.save(reservation));
    }

    /**
     * Lister les réservations, filtrables par statut et/ou par adhérent.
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
     * - RG-05 : on ne peut annuler que si le statut est EN_ATTENTE ou DISPONIBLE
     * - RG-06 : une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état
     */
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));

        // RG-06 : une réservation terminée ne peut plus changer d'état.
        if (reservation.getStatut() == ReservationStatut.ANNULEE
                || reservation.getStatut() == ReservationStatut.EXPIREE
                || reservation.getStatut() == ReservationStatut.HONOREE) {
            throw new BusinessRuleException("RG-06 : une réservation " + reservation.getStatut()
                    + " ne peut plus changer d'état.");
        }

        // RG-05 : on ne peut annuler qu'une réservation EN_ATTENTE ou DISPONIBLE.
        if (reservation.getStatut() != ReservationStatut.EN_ATTENTE
                && reservation.getStatut() != ReservationStatut.DISPONIBLE) {
            throw new BusinessRuleException("RG-05 : on ne peut annuler qu'une réservation EN_ATTENTE ou DISPONIBLE.");
        }

        reservation.setStatut(ReservationStatut.ANNULEE);
        return toResponse(reservationRepository.save(reservation));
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
