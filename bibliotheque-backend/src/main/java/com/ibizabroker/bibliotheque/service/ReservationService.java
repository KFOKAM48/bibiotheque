package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.enums.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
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
     * Créer une réservation.
     * RG-01 : On ne peut réserver qu'un livre indisponible (noOfCopies == 0).
     * RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre.
     * RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.
     * RG-04 : dateExpiration = dateReservation + 7 jours.
     */
    public ReservationResponse creerReservation(ReservationRequest request) {
        // Validation des champs obligatoires
        if (request.getLivreId() == null) {
            throw new IllegalArgumentException("Le champ 'livreId' est obligatoire.");
        }
        if (request.getAdherentId() == null) {
            throw new IllegalArgumentException("Le champ 'adherentId' est obligatoire.");
        }

        // Vérifier que le livre existe
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec l'id " + request.getLivreId() + " introuvable."));

        // Vérifier que l'adhérent existe
        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Utilisateur avec l'id " + request.getAdherentId() + " introuvable."));

        // RG-01 : On ne peut réserver qu'un livre indisponible.
        // noOfCopies est un Integer nullable : un livre saisi sans nombre d'exemplaires
        // vaut null en base et doit être traité comme un stock à zéro, pas faire planter.
        int stock = livre.getNoOfCopies() == null ? 0 : livre.getNoOfCopies();
        if (stock > 0) {
            throw new ConflictException("Ce livre est disponible (" + stock + " exemplaire(s) en stock). Vous pouvez l'emprunter directement sans le réserver.");
        }

        // RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        List<StatutReservation> statutsActifs = Arrays.asList(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);
        List<Reservation> reservationsExistantes = reservationRepository
                .findByLivreBookIdAndAdherentUserIdAndStatutIn(request.getLivreId(), request.getAdherentId(), statutsActifs);
        if (!reservationsExistantes.isEmpty()) {
            throw new ConflictException("Vous avez déjà une réservation en cours pour ce livre. Annulez-la d'abord pour en créer une nouvelle.");
        }

        // RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long nbReservationsActives = reservationRepository
                .countByAdherentUserIdAndStatutIn(request.getAdherentId(), statutsActifs);
        if (nbReservationsActives >= 3) {
            throw new ConflictException("Vous avez atteint la limite de 3 réservations actives. Annulez une réservation existante pour en créer une nouvelle.");
        }

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(LocalDateTime.now());
        reservation.setDateExpiration(reservation.getDateReservation().plusDays(7));
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * Lister les réservations, filtrable par statut et par adhérent.
     */
    public List<ReservationResponse> listerReservations(StatutReservation statut, Integer adherentId) {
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


    public ReservationResponse consulterReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        return toResponse(reservation);
    }

    /**
     * Annuler une réservation.
     * RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE.
     * RG-06 : Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état.
     */
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));

        // RG-06 : État final ne peut plus changer
        if (reservation.getStatut() == StatutReservation.ANNULEE
                || reservation.getStatut() == StatutReservation.EXPIREE
                || reservation.getStatut() == StatutReservation.HONOREE) {
            throw new ConflictException("Cette réservation est déjà \"" + reservation.getStatut() + "\" et ne peut plus être modifiée.");
        }

        // RG-05 : Annulation possible seulement si EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.DISPONIBLE) {
            throw new ConflictException("Seules les réservations en attente ou disponibles peuvent être annulées.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * Supprimer une réservation.
     */
    public void supprimerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }

    /**
     * Convertir une entité Reservation en ReservationResponse.
     */
    private ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(
                reservation.getReservationId(),
                reservation.getLivre(),
                reservation.getAdherent(),
                reservation.getDateReservation(),
                reservation.getDateExpiration(),
                reservation.getStatut()
        );
    }
}
