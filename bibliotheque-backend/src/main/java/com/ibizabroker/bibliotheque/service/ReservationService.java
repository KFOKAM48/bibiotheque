package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.BadRequestException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.ReservationConflictException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    private static final int MAX_RESERVATIONS_ACTIVES = 3;
    private static final int DUREE_VALIDITE_JOURS = 7;

    // Statuts considérés comme "actifs" (RG-02, RG-03)
    private static final List<ReservationStatut> STATUTS_ACTIFS = Arrays.asList(
            ReservationStatut.EN_ATTENTE,
            ReservationStatut.DISPONIBLE
    );

    // Statuts terminaux — pas de changement possible (RG-06)
    private static final List<ReservationStatut> STATUTS_TERMINAUX = Arrays.asList(
            ReservationStatut.ANNULEE,
            ReservationStatut.EXPIREE,
            ReservationStatut.HONOREE
    );

    /**
     * Créer une réservation (POST /api/reservations)
     *
     * RG-01 : On ne peut réserver qu'un livre indisponible (noOfCopies < 1)
     * RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
     * RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
     * RG-04 : dateExpiration = dateReservation + 7 jours
     */
    public ReservationResponse creer(ReservationRequest request) {
        // Validation des champs obligatoires
        if (request.getLivreId() == null) {
            throw new BadRequestException("Le champ 'livreId' est obligatoire.");
        }
        if (request.getAdherentId() == null) {
            throw new BadRequestException("Le champ 'adherentId' est obligatoire.");
        }

        // Vérifier que le livre existe
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec l'id " + request.getLivreId() + " introuvable."));

        // Vérifier que l'adhérent existe
        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec l'id " + request.getAdherentId() + " introuvable."));

        // RG-01 : On ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() > 0) {
            throw new ReservationConflictException(
                    "RG-01 : Impossible de réserver le livre \"" + livre.getBookName()
                            + "\" — il est encore disponible (" + livre.getNoOfCopies() + " exemplaire(s)).");
        }

        // RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        if (reservationRepository.existsByAdherentUserIdAndLivreBookIdAndStatutIn(
                adherent.getUserId(), livre.getBookId(), STATUTS_ACTIFS)) {
            throw new ReservationConflictException(
                    "RG-02 : L'adhérent " + adherent.getName()
                            + " a déjà une réservation active pour le livre \"" + livre.getBookName() + "\".");
        }

        // RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long reservationsActives = reservationRepository.countByAdherentUserIdAndStatutIn(
                adherent.getUserId(), STATUTS_ACTIFS);
        if (reservationsActives >= MAX_RESERVATIONS_ACTIVES) {
            throw new ReservationConflictException(
                    "RG-03 : L'adhérent " + adherent.getName()
                            + " a déjà " + reservationsActives + " réservation(s) active(s). Maximum autorisé : " + MAX_RESERVATIONS_ACTIVES + ".");
        }

        // Créer la réservation (RG-04 : dateExpiration = dateReservation + 7 jours)
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);

        Date maintenant = new Date();
        reservation.setDateReservation(maintenant);

        Calendar cal = Calendar.getInstance();
        cal.setTime(maintenant);
        cal.add(Calendar.DATE, DUREE_VALIDITE_JOURS);
        reservation.setDateExpiration(cal.getTime());

        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return new ReservationResponse(saved);
    }

    /**
     * Lister les réservations (GET /api/reservations)
     * Filtrable par statut et/ou adhérent
     */
    public List<ReservationResponse> lister(ReservationStatut statut, Integer adherentId) {
        List<Reservation> reservations;

        if (statut != null && adherentId != null) {
            reservations = reservationRepository.findByStatutAndAdherentUserId(statut, adherentId);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }

        List<ReservationResponse> responses = new ArrayList<>();
        for (Reservation r : reservations) {
            responses.add(new ReservationResponse(r));
        }
        return responses;
    }

    /**
     * Consulter une réservation (GET /api/reservations/{id})
     */
    public ReservationResponse consulter(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        return new ReservationResponse(reservation);
    }

    /**
     * Annuler une réservation (PATCH /api/reservations/{id}/annuler)
     *
     * RG-05 : Annulation possible uniquement si statut = EN_ATTENTE ou DISPONIBLE
     * RG-06 : Statuts terminaux ne changent plus d'état
     */
    public ReservationResponse annuler(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));

        // RG-06 : Statuts terminaux — pas de changement possible
        if (STATUTS_TERMINAUX.contains(reservation.getStatut())) {
            throw new ReservationConflictException(
                    "RG-06 : Impossible d'annuler une réservation avec le statut " + reservation.getStatut()
                            + ". Seules les réservations EN_ATTENTE ou DISPONIBLE peuvent être annulées.");
        }

        // RG-05 : Annulation possible uniquement si EN_ATTENTE ou DISPONIBLE
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ReservationConflictException(
                    "RG-05 : Annulation refusée. Statut actuel : " + reservation.getStatut()
                            + ". Seules les réservations EN_ATTENTE ou DISPONIBLE peuvent être annulées.");
        }

        reservation.setStatut(ReservationStatut.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return new ReservationResponse(saved);
    }

    /**
     * Supprimer une réservation (DELETE /api/reservations/{id})
     */
    public void supprimer(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }
}
