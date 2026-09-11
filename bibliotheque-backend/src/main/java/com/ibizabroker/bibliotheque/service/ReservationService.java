package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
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

    /**
     * POST /api/reservations — Créer une réservation
     */
    public ReservationResponse creer(ReservationRequest request) {
        // Validation des champs requis → 400
        if (request.getLivreId() == null && request.getAdherentId() == null) {
            throw new BadRequestException("Champs obligatoires manquants : livreId et adherentId");
        }
        if (request.getLivreId() == null) {
            throw new BadRequestException("Champ obligatoire manquant : livreId");
        }
        if (request.getAdherentId() == null) {
            throw new BadRequestException("Champ obligatoire manquant : adherentId");
        }

        // Vérifier que le livre existe (404)
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + request.getLivreId() + " introuvable."));

        // Vérifier que l'adherent existe (404)
        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec id " + request.getAdherentId() + " introuvable."));

        // RG-01 : On ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01 : Ce livre est disponible (" + livre.getNoOfCopies() + " exemplaire(s)), réservation refusée.");
        }

        List<ReservationStatut> statutsActifs = Arrays.asList(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);

        // RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur le même livre
        long reservationsActivesMemeLivre = reservationRepository
                .countByAdherentUserIdAndLivreBookIdAndStatutIn(request.getAdherentId(), request.getLivreId(), statutsActifs);
        if (reservationsActivesMemeLivre > 0) {
            throw new ConflictException("RG-02 : Vous avez déjà une réservation active pour ce livre.");
        }

        // RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long nbReservationsActives = reservationRepository
                .countByAdherentUserIdAndStatutIn(request.getAdherentId(), statutsActifs);
        if (nbReservationsActives >= 3) {
            throw new ConflictException("RG-03 : Vous avez déjà 3 réservations actives. Impossible d'en ajouter une.");
        }

        // Création de la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(new Date());

        // RG-04 : dateExpiration = dateReservation + 7 jours
        Calendar cal = Calendar.getInstance();
        cal.setTime(reservation.getDateReservation());
        cal.add(Calendar.DAY_OF_MONTH, 7);
        reservation.setDateExpiration(cal.getTime());

        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * GET /api/reservations — Lister, filtrable par statut et par adhérent
     */
    public List<ReservationResponse> lister(Integer adherentId, ReservationStatut statut) {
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
     * GET /api/reservations/{id} — Consulter
     */
    public ReservationResponse consulter(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
        return toResponse(reservation);
    }

    /**
     * PATCH /api/reservations/{id}/annuler — Annuler
     */
    public ReservationResponse annuler(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));

        // RG-05 : Annulation uniquement si EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != ReservationStatut.EN_ATTENTE
                && reservation.getStatut() != ReservationStatut.DISPONIBLE) {
            throw new ConflictException("RG-05 : Annulation impossible. Le statut actuel est " + reservation.getStatut()
                    + ". Seules les réservations EN_ATTENTE ou DISPONIBLE peuvent être annulées.");
        }

        reservation.setStatut(ReservationStatut.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return toResponse(saved);
    }

    /**
     * DELETE /api/reservations/{id} — Supprimer
     */
    public void supprimer(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }

    /**
     * GET /api/reservations/expirees — Lister les réservations expirées (bonus)
     * Si adherentId est fourni, ne renvoie que les réservations de cet adhérent (RS-05).
     */
    public List<ReservationResponse> listerExpirees(Integer adherentId) {
        List<Reservation> expirees = reservationRepository.findByDateExpirationBefore(new Date());
        if (adherentId != null) {
            expirees = expirees.stream()
                    .filter(r -> r.getAdherent().getUserId().equals(adherentId))
                    .collect(Collectors.toList());
        }
        return expirees.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Passe automatiquement en EXPIREE les réservations dont la date d'expiration est dépassée (bonus)
     * Appelé avant chaque lecture pour assurer la fraîcheur des statuts.
     */
    public int marquerExpirees() {
        List<ReservationStatut> statutsActifs = Arrays.asList(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);
        List<Reservation> aExpirer = reservationRepository
                .findByStatutInAndDateExpirationBefore(statutsActifs, new Date());
        for (Reservation r : aExpirer) {
            r.setStatut(ReservationStatut.EXPIREE);
        }
        reservationRepository.saveAll(aExpirer);
        return aExpirer.size();
    }

    /**
     * Convertit une entité Reservation en DTO de réponse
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
