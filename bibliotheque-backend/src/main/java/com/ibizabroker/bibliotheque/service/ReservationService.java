package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationCreateRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private static final List<ReservationStatus> ACTIVE_STATUSES = Arrays.asList(
            ReservationStatus.EN_ATTENTE, ReservationStatus.DISPONIBLE
    );
    private static final long MAX_ACTIVE_RESERVATIONS = 3;

    private final ReservationRepository reservationRepository;
    private final BooksRepository booksRepository;
    private final UsersRepository usersRepository;

    public ReservationService(ReservationRepository reservationRepository,
                              BooksRepository booksRepository,
                              UsersRepository usersRepository) {
        this.reservationRepository = reservationRepository;
        this.booksRepository = booksRepository;
        this.usersRepository = usersRepository;
    }

    @Transactional
    public ReservationResponse create(ReservationCreateRequest request) {
        requireReservationRole();
        if (request.getLivreId() == null) {
            throw new IllegalArgumentException("livreId est obligatoire.");
        }

        Users adherent = isLibrarian() ? findAdherent(request.getAdherentId()) : currentUser();
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec l'identifiant " + request.getLivreId() + " introuvable."));

        // Un ADHERENT ne choisit jamais l'identité enregistrée : elle vient du JWT.
        // Un BIBLIOTHECAIRE peut en revanche créer pour l'adhérent indiqué.

        // RG-01 : seul un livre dont tous les exemplaires sont empruntés peut être réservé.
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new BusinessRuleException("RG-01 : un livre disponible ne peut pas être réservé.");
        }

        // RG-02 : pas de doublon actif pour le même adhérent et le même livre.
        if (reservationRepository.existsByLivreBookIdAndAdherentUserIdAndStatutIn(
                livre.getBookId(), adherent.getUserId(), ACTIVE_STATUSES)) {
            throw new BusinessRuleException("RG-02 : l'adhérent possède déjà une réservation active pour ce livre.");
        }

        // RG-03 : trois réservations actives au maximum par adhérent.
        if (reservationRepository.countByAdherentUserIdAndStatutIn(adherent.getUserId(), ACTIVE_STATUSES)
                >= MAX_ACTIVE_RESERVATIONS) {
            throw new BusinessRuleException("RG-03 : un adhérent ne peut pas avoir plus de 3 réservations actives.");
        }

        Instant now = Instant.now();
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(Date.from(now));
        // RG-04 : la date d'expiration est exclusivement calculée par le serveur.
        reservation.setDateExpiration(Date.from(now.plus(7, ChronoUnit.DAYS)));
        reservation.setStatut(ReservationStatus.EN_ATTENTE);

        return toResponse(reservationRepository.save(reservation));
    }

    public List<ReservationResponse> findAll(ReservationStatus statut, Integer adherentId) {
        requireReservationRole();
        if (!isLibrarian()) {
            // RS-05 : les paramètres fournis par le client ne permettent pas de
            // sortir du périmètre de l'adhérent connecté.
            adherentId = currentUser().getUserId();
        }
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
        return reservations.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public ReservationResponse findById(Integer id) {
        requireReservationRole();
        Reservation reservation = getReservation(id);
        requireOwnerOrLibrarian(reservation);
        return toResponse(reservation);
    }

    @Transactional
    public ReservationResponse cancel(Integer id) {
        requireReservationRole();
        Reservation reservation = getReservation(id);
        requireOwnerOrLibrarian(reservation);
        // RG-05 et RG-06 : une réservation terminée ne peut plus être modifiée.
        if (!ACTIVE_STATUSES.contains(reservation.getStatut())) {
            throw new BusinessRuleException("RG-05/RG-06 : seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée.");
        }
        reservation.setStatut(ReservationStatus.ANNULEE);
        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public void delete(Integer id) {
        requireLibrarian();
        reservationRepository.delete(getReservation(id));
    }

    private Reservation getReservation(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'identifiant " + id + " introuvable."));
    }

    private Users findAdherent(Integer adherentId) {
        if (adherentId == null) {
            throw new IllegalArgumentException("adherentId est obligatoire pour un bibliothécaire.");
        }
        return usersRepository.findById(adherentId)
                .orElseThrow(() -> new NotFoundException("Adhérent avec l'identifiant " + adherentId + " introuvable."));
    }

    private Users currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Utilisateur non authentifié.");
        }
        return usersRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Utilisateur authentifié introuvable."));
    }

    private boolean isLibrarian() {
        return hasAuthority("ROLE_BIBLIOTHECAIRE") || hasAuthority("ROLE_Admin");
    }

    private void requireReservationRole() {
        if (!isLibrarian() && !hasAuthority("ROLE_ADHERENT") && !hasAuthority("ROLE_User")) {
            throw new AccessDeniedException("Rôle insuffisant.");
        }
    }

    private void requireLibrarian() {
        if (!isLibrarian()) {
            throw new AccessDeniedException("Action réservée au bibliothécaire.");
        }
    }

    private void requireOwnerOrLibrarian(Reservation reservation) {
        if (!isLibrarian() && !reservation.getAdherent().getUserId().equals(currentUser().getUserId())) {
            throw new AccessDeniedException("Cette réservation appartient à un autre adhérent.");
        }
    }

    private boolean hasAuthority(String expectedAuthority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(expectedAuthority::equals);
    }

    private ReservationResponse toResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setId(reservation.getId());
        response.setLivreId(reservation.getLivre().getBookId());
        response.setAdherentId(reservation.getAdherent().getUserId());
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());
        return response;
    }
}
