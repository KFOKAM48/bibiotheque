package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Users;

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
    // ReservationService.java

    @Transactional
    public ReservationResponseDTO creerReservation(ReservationRequestDTO request) {
        // RG-02 : Vérifier que livreId est présent
        if (request.getLivreId() == null) {
            throw new IllegalArgumentException("livreId est obligatoire");
        }

        // ⭐ RS-04 : L'identité vient du TOKEN, pas du corps de la requête
        Users adherent = getUtilisateurConnecte();

        // Si l'utilisateur est ADHERENT, il ne peut PAS créer une réservation
        // pour un autre adhérent (RS-04)
        if (isAdherent()) {
            // On ignore complètement le adherentId du body
            // On utilise uniquement l'utilisateur connecté
            // (déjà fait ci-dessus avec getUtilisateurConnecte())
        } else if (isBibliothecaire()) {
            // Le BIBLIOTHECAIRE peut créer une réservation pour n'importe qui
            if (request.getAdherentId() == null) {
                throw new IllegalArgumentException("adherentId est obligatoire");
            }
            adherent = usersRepository.findById(request.getAdherentId())
                    .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'id: " + request.getAdherentId()));
        }

        // Récupérer le livre
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new IllegalArgumentException("Livre non trouvé avec l'id: " + request.getLivreId()));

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
    // ReservationService.java

    @Transactional
    public ReservationResponseDTO annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Réservation non trouvée avec l'id: " + id));

        // ⭐ RS-03 : Un ADHERENT ne peut annuler que ses propres réservations
        if (isAdherent()) {
            Users utilisateurConnecte = getUtilisateurConnecte();
            if (!reservation.getAdherent().getUserId().equals(utilisateurConnecte.getUserId())) {
                throw new SecurityException("RS-03: Vous n'avez pas accès à cette réservation");
            }
        }

        // RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE
        if (reservation.getStatut() != ReservationStatus.EN_ATTENTE &&
                reservation.getStatut() != ReservationStatus.DISPONIBLE) {
            throw new IllegalStateException("RG-05: Impossible d'annuler une réservation avec le statut: " + reservation.getStatut());
        }

        // RG-06 : Une réservation ANNULÉE ne peut plus changer d'état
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
    // ReservationService.java

    public List<ReservationResponseDTO> listerReservations(String statut, Integer adherentId) {
        List<Reservation> reservations;
        Users utilisateurConnecte = getUtilisateurConnecte();

        // ⭐ RS-05 : Un ADHERENT ne voit que ses propres réservations
        if (isAdherent()) {
            reservations = reservationRepository.findByAdherent(utilisateurConnecte);
        } else if (isBibliothecaire()) {
            // Le BIBLIOTHECAIRE voit tout
            if (adherentId != null) {
                Users adherent = usersRepository.findById(adherentId)
                        .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'id: " + adherentId));
                reservations = reservationRepository.findByAdherent(adherent);
            } else if (statut != null) {
                try {
                    ReservationStatus status = ReservationStatus.valueOf(statut.toUpperCase());
                    reservations = reservationRepository.findByStatut(status);
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("Statut invalide. Valeurs acceptées: EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE");
                }
            } else {
                reservations = reservationRepository.findAll();
            }
        } else {
            throw new IllegalStateException("Rôle non autorisé");
        }

        return reservations.stream()
                .map(this::convertToDTO)
                .collect(java.util.stream.Collectors.toList());
    }
    /**
     * Récupérer une réservation par son id
     */
    // ReservationService.java

    public ReservationResponseDTO getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Réservation non trouvée avec l'id: " + id));

        // ⭐ RS-03 : Un ADHERENT ne peut voir que ses propres réservations
        if (isAdherent()) {
            Users utilisateurConnecte = getUtilisateurConnecte();
            if (!reservation.getAdherent().getUserId().equals(utilisateurConnecte.getUserId())) {
                throw new SecurityException("RS-03: Vous n'avez pas accès à cette réservation");
            }
        }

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
    private Users getUtilisateurConnecte() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("Aucun utilisateur authentifié");
        }

        String username = authentication.getName();
        return usersRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Utilisateur non trouvé: " + username));
    }

    // ⭐ Vérifier si l'utilisateur est BIBLIOTHECAIRE
    private boolean isBibliothecaire() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_BIBLIOTHECAIRE")
                        || a.getAuthority().equals("BIBLIOTHECAIRE"));
    }

    // ⭐ Vérifier si l'utilisateur est ADHERENT
    private boolean isAdherent() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADHERENT")
                        || a.getAuthority().equals("ADHERENT"));
    }
}