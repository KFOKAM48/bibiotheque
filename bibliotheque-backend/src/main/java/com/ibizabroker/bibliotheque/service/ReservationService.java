package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Arrays;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final BooksRepository booksRepository;
    private final UsersRepository usersRepository;

    // Constructeur manuel
    public ReservationService(ReservationRepository reservationRepository,
                              BooksRepository booksRepository,
                              UsersRepository usersRepository) {
        this.reservationRepository = reservationRepository;
        this.booksRepository = booksRepository;
        this.usersRepository = usersRepository;
    }

    // Liste des statuts considérés comme "actifs" (non terminés)
    private static final List<ReservationStatus> STATUTS_ACTIFS = Arrays.asList(
            ReservationStatus.EN_ATTENTE,
            ReservationStatus.DISPONIBLE
    );

    // Liste des statuts terminés (plus modifiables)
    private static final List<ReservationStatus> STATUTS_TERMINES = Arrays.asList(
            ReservationStatus.ANNULEE,
            ReservationStatus.EXPIREE,
            ReservationStatus.HONOREE
    );

    /**
     * Créer une réservation
     */
    @Transactional
    public ReservationResponseDTO creerReservation(ReservationRequestDTO request) {
        // RG-02 : Vérifier que livreId et adherentId sont présents
        if (request.getLivreId() == null) {
            throw new IllegalArgumentException("livreId est obligatoire");
        }
        if (request.getAdherentId() == null) {
            throw new IllegalArgumentException("adherentId est obligatoire");
        }

        // Récupérer le livre et l'adhérent
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new IllegalArgumentException("Livre non trouvé avec l'id: " + request.getLivreId()));

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'id: " + request.getAdherentId()));

        // RG-01 : On ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() > 0) {
            throw new IllegalStateException("RG-01: Le livre est disponible, vous ne pouvez pas le réserver");
        }

        // RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        boolean reservationExistante = reservationRepository.existsByAdherentAndLivreAndStatutNotIn(
                adherent, livre, STATUTS_TERMINES
        );
        if (reservationExistante) {
            throw new IllegalStateException("RG-02: Vous avez déjà une réservation active pour ce livre");
        }

        // RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long nbReservationsActives = reservationRepository.countByAdherentAndStatutNotIn(
                adherent, STATUTS_TERMINES
        );
        if (nbReservationsActives >= 3) {
            throw new IllegalStateException("RG-03: Vous avez déjà 3 réservations actives, impossible d'en ajouter une nouvelle");
        }

        // Créer la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);

        // RG-04 : dateReservation = maintenant, dateExpiration = +7 jours
        Date maintenant = new Date();
        reservation.setDateReservation(maintenant);

        Calendar cal = Calendar.getInstance();
        cal.setTime(maintenant);
        cal.add(Calendar.DAY_OF_MONTH, 7);
        reservation.setDateExpiration(cal.getTime());

        // Statut initial : EN_ATTENTE
        reservation.setStatut(ReservationStatus.EN_ATTENTE);

        // Sauvegarder
        Reservation saved = reservationRepository.save(reservation);

        // Convertir en DTO et retourner
        return convertToDTO(saved);
    }

    /**
     * Annuler une réservation
     */
    @Transactional
    public ReservationResponseDTO annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Réservation non trouvée avec l'id: " + id));

        // RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != ReservationStatus.EN_ATTENTE &&
                reservation.getStatut() != ReservationStatus.DISPONIBLE) {
            throw new IllegalStateException("RG-05: Impossible d'annuler une réservation avec le statut: " + reservation.getStatut());
        }

        // RG-06 : Une réservation ANNULÉE ne peut plus changer d'état
        // (on la passe à ANNULEE)
        reservation.setStatut(ReservationStatus.ANNULEE);

        Reservation updated = reservationRepository.save(reservation);
        return convertToDTO(updated);
    }

    /**
     * Supprimer une réservation (DELETE)
     */
    @Transactional
    public void supprimerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Réservation non trouvée avec l'id: " + id));

        // On peut supprimer même si terminée (le sujet le permet)
        reservationRepository.delete(reservation);
    }

    /**
     * Récupérer toutes les réservations (avec filtres optionnels)
     */
    public List<ReservationResponseDTO> listerReservations(String statut, Integer adherentId) {
        List<Reservation> reservations;

        if (adherentId != null) {
            // Filtrer par adhérent
            Users adherent = usersRepository.findById(adherentId)
                    .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'id: " + adherentId));
            reservations = reservationRepository.findByAdherent(adherent);
        } else if (statut != null) {
            // Filtrer par statut
            try {
                ReservationStatus status = ReservationStatus.valueOf(statut.toUpperCase());
                reservations = reservationRepository.findByStatut(status);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Statut invalide. Valeurs acceptées: EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE");
            }
        } else {
            // Pas de filtre : tout récupérer
            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::convertToDTO)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Récupérer une réservation par son id
     */
    public ReservationResponseDTO getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Réservation non trouvée avec l'id: " + id));
        return convertToDTO(reservation);
    }

    /**
     * Convertir Reservation → ReservationResponseDTO
     */
    // ReservationService.java

    private ReservationResponseDTO convertToDTO(Reservation reservation) {
        ReservationResponseDTO dto = new ReservationResponseDTO();
        dto.setId(reservation.getId());
        dto.setLivreTitre(reservation.getLivre().getBookName());
        dto.setLivreAuteur(reservation.getLivre().getBookAuthor());

        // ⭐ MODIFICATION : Utiliser username au lieu de name
        // Avant : dto.setAdherentNom(reservation.getAdherent().getName());
        dto.setAdherentNom(reservation.getAdherent().getUsername()); // ← A1, A2, etc.

        dto.setDateReservation(reservation.getDateReservation());
        dto.setDateExpiration(reservation.getDateExpiration());
        dto.setStatut(reservation.getStatut().name());
        return dto;
    }
}