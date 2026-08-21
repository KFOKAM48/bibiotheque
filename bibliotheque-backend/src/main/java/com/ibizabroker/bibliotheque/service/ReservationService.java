package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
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

    // Statuts considérés comme "actifs" (RG : une réservation active = EN_ATTENTE ou DISPONIBLE)
    private static final List<StatutReservation> STATUTS_ACTIFS = Arrays.asList(
            StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);

    /**
     * Créer une réservation.
     * - Le client n'envoie que livreId et adherentId.
     * - Validation 400 si l'un des deux manque.
     * - RG-01 : on ne peut réserver qu'un livre indisponible (noOfCopies == 0).
     * - RG-02 : un adhérent ne peut avoir qu'une seule réservation active sur un même livre.
     * - RG-03 : un adhérent ne peut pas dépasser 3 réservations actives simultanées.
     * - RG-04 : dateExpiration = dateReservation + 7 jours.
     */
    public ReservationResponse creerReservation(ReservationRequest request) {
        // Validation 400 : champs obligatoires
        if (request.getLivreId() == null && request.getAdherentId() == null) {
            throw new IllegalArgumentException("Les champs 'livreId' et 'adherentId' sont obligatoires.");
        }
        if (request.getLivreId() == null) {
            throw new IllegalArgumentException("Le champ 'livreId' est obligatoire.");
        }
        if (request.getAdherentId() == null) {
            throw new IllegalArgumentException("Le champ 'adherentId' est obligatoire.");
        }

        // Vérifier que le livre existe (404)
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + request.getLivreId() + " introuvable."));

        // Vérifier que l'adhérent existe (404)
        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Adhérent avec l'id " + request.getAdherentId() + " introuvable."));

        // RG-01 : On ne peut réserver qu'un livre indisponible (noOfCopies == 0)
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 : On ne peut réserver qu'un livre indisponible. " +
                    "Le livre \"" + livre.getBookName() + "\" est encore disponible (" +
                    livre.getNoOfCopies() + " exemplaire(s)).");
        }

        // RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        List<Reservation> reservationsExistantes = reservationRepository
                .findByLivreBookIdAndAdherentUserIdAndStatutIn(
                        request.getLivreId(), request.getAdherentId(), STATUTS_ACTIFS);
        if (!reservationsExistantes.isEmpty()) {
            throw new ConflictException(
                    "RG-02 : Un adhérent ne peut avoir qu'une seule réservation active " +
                    "sur un même livre.");
        }

        // RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long nbReservationsActives = reservationRepository
                .countByAdherentUserIdAndStatutIn(request.getAdherentId(), STATUTS_ACTIFS);
        if (nbReservationsActives >= 3) {
            throw new ConflictException(
                    "RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.");
        }

        // RG-04 : dateExpiration = dateReservation + 7 jours
        Date dateReservation = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(dateReservation);
        calendar.add(Calendar.DAY_OF_MONTH, 7);
        Date dateExpiration = calendar.getTime();

        // Créer la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(dateReservation);
        reservation.setDateExpiration(dateExpiration);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * Lister les réservations, filtrable par statut et par adhérent.
     */
    public List<ReservationResponse> listerReservations(Integer adherentId, StatutReservation statut) {
        List<Reservation> reservations;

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

    /**
     * Consulter une réservation par son id.
     */
    public ReservationResponse consulterReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " introuvable."));
        return toResponse(reservation);
    }

    /**
     * Annuler une réservation.
     * - RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE.
     * - RG-06 : Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état.
     */
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " introuvable."));

        // RG-06 : Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état
        if (reservation.getStatut() == StatutReservation.ANNULEE ||
            reservation.getStatut() == StatutReservation.EXPIREE ||
            reservation.getStatut() == StatutReservation.HONOREE) {
            throw new ConflictException(
                    "RG-06 : Une réservation " + reservation.getStatut() +
                    " ne peut plus changer d'état.");
        }

        // RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE &&
            reservation.getStatut() != StatutReservation.DISPONIBLE) {
            throw new ConflictException(
                    "RG-05 : Une réservation ne peut être annulée que si son statut " +
                    "est EN_ATTENTE ou DISPONIBLE.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation updated = reservationRepository.save(reservation);
        return toResponse(updated);
    }

    /**
     * Supprimer une réservation.
     */
    public void supprimerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }

    /**
     * Convertir une entité Reservation en DTO ReservationResponse.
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
