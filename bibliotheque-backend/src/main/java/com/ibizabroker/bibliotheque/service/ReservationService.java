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
import com.ibizabroker.bibliotheque.exceptions.ForbiddenException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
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
     * Récupère l'utilisateur authentifié depuis le SecurityContext.
     * RS-04 : l'identité provient toujours du token, jamais du client.
     */
    public Users getAuthenticatedUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return usersRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(
                        "Utilisateur authentifié non trouvé : " + username));
    }

    /**
     * Vérifie si l'utilisateur connecté a le rôle BIBLIOTHECAIRE.
     */
    public boolean isBibliothecaire() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_BIBLIOTHECAIRE"));
    }

    /**
     * Vérifie qu'une réservation appartient à l'utilisateur connecté (si ADHERENT).
     * RS-03 : un adhérent ne doit pas voir les réservations d'un autre.
     */
    private void checkOwnershipOrAdmin(Reservation reservation, Users currentUser) {
        if (!isBibliothecaire()) {
            if (!reservation.getAdherent().getUserId().equals(currentUser.getUserId())) {
                throw new ForbiddenException(
                        "RS-03 : vous n'êtes pas autorisé à accéder à cette réservation.");
            }
        }
    }

    /**
     * Crée une réservation en appliquant les règles RG-01 à RG-04.
     * RS-04 : l'identité de l'adhérent provient du token, pas du body.
     */
    public ReservationResponse createReservation(ReservationRequest request) {
        // RS-04 : L'utilisateur authentifié est déterminé depuis le token
        Users adherent = getAuthenticatedUser();

        // BIBLIOTHECAIRE peut créer pour n'importe quel adhérent
        // ADHERENT crée toujours pour lui-même (ignoré adherentId du client)
        if (isBibliothecaire() && request.getAdherentId() != null) {
            // Le BIBLIOTHECAIRE peut spécifier un autre adhérent
            adherent = usersRepository.findById(request.getAdherentId())
                    .orElseThrow(() -> new NotFoundException(
                            "Adhérent avec l'id " + request.getAdherentId() + " non trouvé."));
        }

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

        // 3. RG-02 : Vérifier qu'il n'existe pas déjà une réservation active pour ce couple adherent/livre
        Optional<Reservation> existingReservation =
                reservationRepository.findByAdherentAndLivreAndStatutIn(adherent, livre, STATUTS_ACTIFS);
        if (existingReservation.isPresent()) {
            throw new ConflictException(
                    "RG-02 : cet adhérent possède déjà une réservation active pour ce livre.");
        }

        // 4. RG-03 : Vérifier la limite de 3 réservations actives
        long count = reservationRepository.countByAdherentAndStatutIn(adherent, STATUTS_ACTIFS);
        if (count >= MAX_RESERVATIONS_ACTIVES) {
            throw new ConflictException(
                    "RG-03 : l'adhérent a atteint la limite de 3 réservations actives.");
        }

        // 5. RG-04 : Calculer les dates côté serveur
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        calendar.add(Calendar.DAY_OF_MONTH, DUREE_VALIDITE_JOURS);
        Date dateExpiration = calendar.getTime();

        // 6. Créer la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(now);
        reservation.setDateExpiration(dateExpiration);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        // 7. Sauvegarder
        Reservation saved = reservationRepository.save(reservation);

        // 8. Convertir en Response
        return toResponse(saved);
    }

    /**
     * Récupère toutes les réservations, avec filtres optionnels.
     * RS-05 : un ADHERENT ne voit que ses propres réservations.
     */
    public List<ReservationResponse> getAllReservations(String statut, Integer adherentId) {
        Users currentUser = getAuthenticatedUser();
        List<Reservation> reservations;

        // RS-05 : Si ADHERENT, forcer le filtre sur ses propres réservations
        if (!isBibliothecaire()) {
            // L'ADHERENT ne voit que ses réservations, peu importe les filtres fournis
            if (statut != null) {
                StatutReservation statutEnum = StatutReservation.valueOf(statut);
                reservations = reservationRepository.findByAdherentAndStatut(currentUser, statutEnum);
            } else {
                reservations = reservationRepository.findByAdherent(currentUser);
            }
        } else {
            // BIBLIOTHECAIRE : accès à toutes les réservations avec filtres optionnels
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
        }

        return reservations.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Récupère une réservation par son ID.
     * RS-03 : vérifie la propriété pour les ADHERENTs.
     */
    public ReservationResponse getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " non trouvée."));

        Users currentUser = getAuthenticatedUser();
        checkOwnershipOrAdmin(reservation, currentUser);

        return toResponse(reservation);
    }

    /**
     * Annule une réservation (RG-05 et RG-06).
     * RS-03 : vérifie la propriété pour les ADHERENTs.
     */
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " non trouvée."));

        // RS-03 : vérifier la propriété avant annulation
        Users currentUser = getAuthenticatedUser();
        checkOwnershipOrAdmin(reservation, currentUser);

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
