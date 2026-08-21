package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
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
     * RG-04 : dateExpiration = dateReservation + 7 jours
     */
    private Date calculerDateExpiration(Date dateReservation) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(dateReservation);
        cal.add(Calendar.DATE, 7);
        return cal.getTime();
    }

    /**
     * Crée une réservation. RG-01 à RG-04.
     */
    public ReservationResponseDTO creerReservation(ReservationRequestDTO dto) {
        // Validation DTO : livreId et adherentId obligatoires (400)
        if (dto.getLivreId() == null && dto.getAdherentId() == null) {
            throw new IllegalArgumentException("Champs requis manquants : livreId et adherentId sont obligatoires.");
        }
        if (dto.getLivreId() == null) {
            throw new IllegalArgumentException("Champ requis manquant : livreId est obligatoire.");
        }
        if (dto.getAdherentId() == null) {
            throw new IllegalArgumentException("Champ requis manquant : adherentId est obligatoire.");
        }

        // Vérifier que le livre existe
        Books livre = booksRepository.findById(dto.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + dto.getLivreId() + " introuvable."));

        // Vérifier que l'adhérent existe
        Users adherent = usersRepository.findById(dto.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec id " + dto.getAdherentId() + " introuvable."));

        // RG-01 : On ne peut réserver qu'un livre indisponible (noOfCopies == 0)
        if (livre.getNoOfCopies() > 0) {
            throw new BusinessRuleException("RG-01 : Impossible de réserver un livre disponible. Ce livre est encore en stock.");
        }

        // RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        List<Reservation> reservationsExistantes = reservationRepository.findByAdherentUserIdAndStatut(
                dto.getAdherentId(), ReservationStatut.EN_ATTENTE);
        List<Reservation> reservationsDisponibles = reservationRepository.findByAdherentUserIdAndStatut(
                dto.getAdherentId(), ReservationStatut.DISPONIBLE);

        List<Reservation> reservationsActivesMemeLivre = new ArrayList<>();
        reservationsActivesMemeLivre.addAll(reservationsExistantes);
        reservationsActivesMemeLivre.addAll(reservationsDisponibles);

        boolean dejaReserve = reservationsActivesMemeLivre.stream()
                .anyMatch(r -> r.getLivre().getBookId().equals(dto.getLivreId()));
        if (dejaReserve) {
            throw new BusinessRuleException("RG-02 : Vous avez déjà une réservation active pour ce livre.");
        }

        // RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long nbReservationsActives = reservationRepository.countByAdherentUserIdAndStatutIn(
                dto.getAdherentId(),
                Arrays.asList(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE));
        if (nbReservationsActives >= 3) {
            throw new BusinessRuleException("RG-03 : Vous ne pouvez pas dépasser 3 réservations actives simultanées.");
        }

        // Créer la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);

        Date dateReservation = new Date();
        reservation.setDateReservation(dateReservation);

        // RG-04 : dateExpiration = dateReservation + 7 jours
        reservation.setDateExpiration(calculerDateExpiration(dateReservation));

        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return ReservationResponseDTO.fromEntity(saved);
    }

    /**
     * Lister les réservations, filtrable par statut et par adhérent.
     */
    public List<ReservationResponseDTO> listerReservations(Integer adherentId, ReservationStatut statut) {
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
                .map(ReservationResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Consulter une réservation par id.
     */
    public ReservationResponseDTO consulterReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
        return ReservationResponseDTO.fromEntity(reservation);
    }

    /**
     * Annuler une réservation. RG-05, RG-06.
     */
    public ReservationResponseDTO annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));

        // RG-06 : Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état
        if (reservation.getStatut() == ReservationStatut.ANNULEE ||
            reservation.getStatut() == ReservationStatut.EXPIREE ||
            reservation.getStatut() == ReservationStatut.HONOREE) {
            throw new BusinessRuleException("RG-06 : Une réservation " + reservation.getStatut() + " ne peut plus être modifiée.");
        }

        // RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE
        // (ici on arrive car on a déjà bloqué les autres statuts ci-dessus)
        reservation.setStatut(ReservationStatut.ANNULEE);

        Reservation saved = reservationRepository.save(reservation);
        return ReservationResponseDTO.fromEntity(saved);
    }

    /**
     * Supprimer une réservation.
     */
    public void supprimerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }

    /**
     * Lister les réservations expirées (statut = EXPIREE).
     */
    public List<ReservationResponseDTO> listerReservationsExpirees() {
        List<Reservation> reservations = reservationRepository.findByStatut(ReservationStatut.EXPIREE);
        return reservations.stream()
                .map(ReservationResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Passer automatiquement en EXPIREE les réservations dont la date d'expiration est dépassée.
     * Traite les statuts EN_ATTENTE et DISPONIBLE dont dateExpiration < maintenant.
     * S'exécute toutes les heures automatiquement via @Scheduled.
     */
    @Scheduled(fixedRate = 3600000) // toutes les heures
    public int expirerReservationsPassees() {
        Date maintenant = new Date();
        List<Reservation> reservationsPassees = reservationRepository.findReservationsPassees(maintenant);
        int count = 0;
        for (Reservation r : reservationsPassees) {
            r.setStatut(ReservationStatut.EXPIREE);
            reservationRepository.save(r);
            count++;
        }
        return count;
    }
}
