package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.InvalidRequestException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Centralise les règles RS-02 à RS-05.
 * User correspond à ADHERENT et Admin à BIBLIOTHECAIRE dans les rôles existants.
 */
@Service
public class ReservationAccessService {

    private final UsersRepository usersRepository;
    private final ReservationRepository reservationRepository;

    public ReservationAccessService(UsersRepository usersRepository,
                                    ReservationRepository reservationRepository) {
        this.usersRepository = usersRepository;
        this.reservationRepository = reservationRepository;
    }

    public boolean isBibliothecaire(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_Admin".equals(authority.getAuthority()));
    }

    public Integer currentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentification requise.");
        }
        Users currentUser = usersRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Utilisateur authentifié introuvable."));
        return currentUser.getUserId();
    }

    public void assertCanCreateFor(Integer adherentId, Authentication authentication) {
        if (adherentId == null) {
            throw new InvalidRequestException("adherentId est obligatoire.");
        }
        if (isBibliothecaire(authentication)) {
            return;
        }
        Integer currentUserId = currentUserId(authentication);
        if (adherentId == null || !currentUserId.equals(adherentId)) {
            throw new AccessDeniedException(
                    "RS-04 : un adhérent ne peut créer une réservation que pour lui-même.");
        }
    }

    public void assertOwnerOrBibliothecaire(Integer reservationId, Authentication authentication) {
        if (isBibliothecaire(authentication)) {
            return;
        }
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + reservationId + " introuvable."));
        if (!currentUserId(authentication).equals(reservation.getAdherent().getUserId())) {
            throw new AccessDeniedException(
                    "RS-03 : cette réservation appartient à un autre adhérent.");
        }
    }
}
