package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final int MAX_RESERVATIONS_ACTIVES = 3;
    private static final int DUREE_VALIDITE_JOURS = 7;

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

    /**
     * Crée une réservation en appliquant les règles RG-01 à RG-04.
     */
    public ReservationResponse createReservation(ReservationRequest request) {
        // 1. Récupérer le livre
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + request.getLivreId() + " non trouvé."));

        // 2. RG-01 : Le livre doit être indisponible (noOfCopies == 0)
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 : impossible de réserver un livre disponible. "
                    + "Le livre \"" + livre.getBookName() + "\" est encore disponible.");
        }

        // 3. Récupérer l'adhérent
        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Adhérent avec l'id " + request.getAdherentId() + " non trouvé."));

        // 4. RG-02 : Vérifier qu'il n'existe pas déjà une réservation active pour ce couple adherent/livre
        Optional<Reservation> existingReservation =
                reservationRepository.findByAdherentAndLivreAndStatutIn(adherent, livre, STATUTS_ACTIFS);
        if (existingReservation.isPresent()) {
            throw new ConflictException(
                    "RG-02 : cet adhérent possède déjà une réservation active pour ce livre.");
        }

        // 5. RG-03 : Vérifier la limite de 3 réservations actives
        long count = reservationRepository.countByAdherentAndStatutIn(adherent, STATUTS_ACTIFS);
        if (count >= MAX_RESERVATIONS_ACTIVES) {
            throw new ConflictException(
                    "RG-03 : l'adhérent a atteint la limite de 3 réservations actives.");
        }

        // 6. RG-04 : Calculer les dates côté serveur
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        calendar.add(Calendar.DAY_OF_MONTH, DUREE_VALIDITE_JOURS);
        Date dateExpiration = calendar.getTime();

        // 7. Créer la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(now);
        reservation.setDateExpiration(dateExpiration);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        // 8. Sauvegarder
        Reservation saved = reservationRepository.save(reservation);

        // 9. Convertir en Response
        return toResponse(saved);
    }

    /**
     * Récupère toutes les réservations, avec filtres optionnels.
     */
    public List<ReservationResponse> getAllReservations(String statut, Integer adherentId) {
        List<Reservation> reservations;

        if (statut != null && adherentId != null) {
            StatutReservation statutEnum = StatutReservation.valueOf(statut);
            Users adherent = usersRepository.findById(adherentId)
                    .orElseThrow(() -> new NotFoundException(
                            "Adhérent avec l'id " + adherentId + " non trouvé."));
            reservations = reservationRepository.findByAdherentAndStatut(adherent, statutEnum);
        } else if (statut != null) {
            StatutReservation statutEnum = StatutReservation.valueOf(statut);
            reservations = reservationRepository.findByStatut(statutEnum);
        } else if (adherentId != null) {
            Users adherent = usersRepository.findById(adherentId)
                    .orElseThrow(() -> new NotFoundException(
                            "Adhérent avec l'id " + adherentId + " non trouvé."));
            reservations = reservationRepository.findByAdherent(adherent);
        } else {
            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Récupère une réservation par son ID.
     */
    public ReservationResponse getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " non trouvée."));
        return toResponse(reservation);
    }

    /**
     * Annule une réservation (RG-05 et RG-06).
     */
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " non trouvée."));

        // RG-05 / RG-06 : Vérifier que le statut est annulable (EN_ATTENTE ou DISPONIBLE)
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.DISPONIBLE) {
            throw new ConflictException(
                    "RG-05 : cette réservation ne peut pas être annulée dans son état actuel ("
                    + reservation.getStatut() + ").");
        }

        // Modifier le statut
        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);

        return toResponse(saved);
    }

    /**
     * Supprime une réservation.
     */
    public void deleteReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " non trouvée."));
        reservationRepository.delete(reservation);
    }

    /**
     * Convertit une entité Reservation en ReservationResponse.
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
