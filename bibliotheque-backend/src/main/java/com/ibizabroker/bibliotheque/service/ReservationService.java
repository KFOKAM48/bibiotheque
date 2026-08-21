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

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    private static final List<ReservationStatut> STATUTS_ACTIFS =
            Arrays.asList(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);

    private static final int MAX_RESERVATIONS_ACTIVES = 3;

    /**
     * Créer une réservation.
     * RG-01 : on ne peut réserver qu'un livre indisponible (noOfCopies == 0).
     * RG-02 : max 1 réservation active par livre et par adhérent.
     * RG-03 : max 3 réservations actives simultanées.
     * RG-04 : dateExpiration = dateReservation + 7 jours.
     */
    @Transactional
    public ReservationResponse creer(ReservationRequest request) {
        // Charger le livre
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + request.getLivreId() + " introuvable."));

        // Charger l'adhérent
        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Adhérent avec l'id " + request.getAdherentId() + " introuvable."));

        // RG-01 : réservation refusée si le livre est disponible
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 : Le livre \"" + livre.getBookName()
                            + "\" est disponible (" + livre.getNoOfCopies()
                            + " exemplaire(s)). Réservation refusée.");
        }

        // RG-02 : une seule réservation active par livre et par adhérent
        List<Reservation> existantes = reservationRepository
                .findByLivreBookIdAndAdherentUserIdAndStatutIn(
                        livre.getBookId(), adherent.getUserId(), STATUTS_ACTIFS);
        if (!existantes.isEmpty()) {
            throw new ConflictException(
                    "RG-02 : L'adhérent " + adherent.getName()
                            + " a déjà une réservation active pour le livre \""
                            + livre.getBookName() + "\".");
        }

        // RG-03 : max 3 réservations actives
        long actives = reservationRepository
                .countByAdherentUserIdAndStatutIn(adherent.getUserId(), STATUTS_ACTIFS);
        if (actives >= MAX_RESERVATIONS_ACTIVES) {
            throw new ConflictException(
                    "RG-03 : L'adhérent " + adherent.getName()
                            + " atteint la limite de " + MAX_RESERVATIONS_ACTIVES
                            + " réservations actives.");
        }

        // Construire l'entité
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        // RG-04 : dates
        Date now = new Date();
        reservation.setDateReservation(now);

        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        cal.add(Calendar.DATE, 7);
        reservation.setDateExpiration(cal.getTime());

        Reservation saved = reservationRepository.save(reservation);
        return ReservationResponse.fromEntity(saved);
    }

    /**
     * Lister les réservations, filtrables par statut et/ou adhérent.
     */
    public List<ReservationResponse> lister(ReservationStatut statut, Integer adherentId) {
        List<Reservation> reservations;

        if (statut != null && adherentId != null) {
            reservations = reservationRepository
                    .findByAdherentUserIdAndStatut(adherentId, statut);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }

        List<ReservationResponse> result = new ArrayList<>();
        for (Reservation r : reservations) {
            result.add(ReservationResponse.fromEntity(r));
        }
        return result;
    }

    /**
     * Consulter une réservation par son id.
     */
    public ReservationResponse consulter(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " introuvable."));
        return ReservationResponse.fromEntity(reservation);
    }

    /**
     * Annuler une réservation.
     * RG-05 : annulation possible uniquement si EN_ATTENTE ou DISPONIBLE.
     * RG-06 : les états terminaux (ANNULEE, EXPIREE, HONOREE) ne changent plus.
     */
    @Transactional
    public ReservationResponse annuler(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " introuvable."));

        // RG-06 : vérifier que le statut n'est pas déjà terminal
        if (reservation.getStatut() == ReservationStatut.ANNULEE
                || reservation.getStatut() == ReservationStatut.EXPIREE
                || reservation.getStatut() == ReservationStatut.HONOREE) {
            throw new ConflictException(
                    "RG-06 : La réservation est en statut " + reservation.getStatut()
                            + ". Aucun changement d'état possible.");
        }

        // RG-05 : annulation possible uniquement si EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != ReservationStatut.EN_ATTENTE
                && reservation.getStatut() != ReservationStatut.DISPONIBLE) {
            throw new ConflictException(
                    "RG-05 : La réservation ne peut être annulée que si elle est"
                            + " EN_ATTENTE ou DISPONIBLE. Statut actuel : "
                            + reservation.getStatut() + ".");
        }

        reservation.setStatut(ReservationStatut.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return ReservationResponse.fromEntity(saved);
    }

    /**
     * Supprimer une réservation (admin).
     */
    @Transactional
    public void supprimer(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }
}
