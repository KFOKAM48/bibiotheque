package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDto;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Porte l'integralite des regles de gestion des reservations (RG-01 a RG-06).
 * L'entite Reservation ne sort jamais de cette classe : tout ce qui est expose
 * au controleur l'est sous forme de ReservationResponseDto.
 */
@Service
public class ReservationService {

    /** RG-03 : nombre maximum de reservations actives par adherent. */
    private static final int MAX_ACTIVE_RESERVATIONS = 3;

    /** RG-04 : duree de validite d'une reservation, en jours. */
    private static final int RESERVATION_DURATION_IN_DAYS = 7;

    /** Une reservation est active si son statut est EN_ATTENTE ou DISPONIBLE. */
    private static final List<ReservationStatus> ACTIVE_STATUSES =
            Arrays.asList(ReservationStatus.EN_ATTENTE, ReservationStatus.DISPONIBLE);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Transactional
    public ReservationResponseDto createReservation(ReservationRequestDto request) {
        Books book = booksRepository.findById(request.getBookId())
                .orElseThrow(() -> new NotFoundException(
                        "Le livre d'identifiant " + request.getBookId() + " n'existe pas."));
        Users member = usersRepository.findById(request.getMemberId())
                .orElseThrow(() -> new NotFoundException(
                        "L'adherent d'identifiant " + request.getMemberId() + " n'existe pas."));

        // RG-01 : on ne peut reserver qu'un livre indisponible.
        if (!isUnavailable(book)) {
            throw new BusinessRuleException("RG-01 : le livre \"" + book.getBookName()
                    + "\" est disponible, il ne peut pas etre reserve.");
        }

        // RG-02 : une seule reservation active par adherent et par livre.
        if (reservationRepository.existsByBook_BookIdAndMember_UserIdAndStatusIn(
                book.getBookId(), member.getUserId(), ACTIVE_STATUSES)) {
            throw new BusinessRuleException("RG-02 : l'adherent " + member.getName()
                    + " a deja une reservation active sur le livre \"" + book.getBookName() + "\".");
        }

        // RG-03 : au maximum 3 reservations actives simultanees par adherent.
        if (reservationRepository.countByMember_UserIdAndStatusIn(member.getUserId(), ACTIVE_STATUSES)
                >= MAX_ACTIVE_RESERVATIONS) {
            throw new BusinessRuleException("RG-03 : l'adherent " + member.getName() + " a deja "
                    + MAX_ACTIVE_RESERVATIONS + " reservations actives, le maximum autorise.");
        }

        // RG-04 : les dates sont calculees par le serveur, jamais fournies par le client.
        LocalDateTime reservationDate = LocalDateTime.now();

        Reservation reservation = new Reservation();
        reservation.setBook(book);
        reservation.setMember(member);
        reservation.setReservationDate(reservationDate);
        reservation.setExpirationDate(reservationDate.plusDays(RESERVATION_DURATION_IN_DAYS));
        reservation.setStatus(ReservationStatus.EN_ATTENTE);

        return toDto(reservationRepository.save(reservation));
    }

    @Transactional(readOnly = true)
    public List<ReservationResponseDto> getReservations(ReservationStatus status, Integer memberId) {
        List<Reservation> reservations;
        if (status != null && memberId != null) {
            reservations = reservationRepository.findByStatusAndMember_UserId(status, memberId);
        } else if (status != null) {
            reservations = reservationRepository.findByStatus(status);
        } else if (memberId != null) {
            reservations = reservationRepository.findByMember_UserId(memberId);
        } else {
            reservations = reservationRepository.findAll();
        }
        return reservations.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ReservationResponseDto getReservationById(Integer id) {
        return toDto(findOrThrow(id));
    }

    @Transactional
    public ReservationResponseDto cancelReservation(Integer id) {
        Reservation reservation = findOrThrow(id);

        // RG-05 / RG-06 : seule une reservation active peut encore changer d'etat.
        if (!ACTIVE_STATUSES.contains(reservation.getStatus())) {
            throw new BusinessRuleException("RG-05 : une reservation ne peut etre annulee que si son"
                    + " statut est EN_ATTENTE ou DISPONIBLE (statut actuel : "
                    + reservation.getStatus() + ").");
        }

        // Verifier que l'utilisateur est autorise a annuler cette reservation.
        // Un Admin peut annuler n'importe quelle reservation.
        // Un User ne peut annuler que les siennes.
        String currentUsername = getCurrentUsername();
        Users currentUser = usersRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new NotFoundException(
                        "Utilisateur courant introuvable : " + currentUsername));

        boolean isAdmin = currentUser.getRole().stream()
                .anyMatch(role -> "Admin".equals(role.getRoleName()));

        if (!isAdmin && !reservation.getMember().getUserId().equals(currentUser.getUserId())) {
            throw new AccessDeniedException(
                    "Vous ne pouvez annuler que vos propres reservations.");
        }

        reservation.setStatus(ReservationStatus.ANNULEE);
        return toDto(reservationRepository.save(reservation));
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Non authentifie.");
        }
        return auth.getName();
    }

    @Transactional
    public void deleteReservation(Integer id) {
        reservationRepository.delete(findOrThrow(id));
    }

    /**
     * Appelee au retour d'un exemplaire : la plus ancienne reservation en attente
     * sur ce livre passe a DISPONIBLE, son adherent peut donc etre prevenu.
     * Un exemplaire rendu ne libere qu'une seule reservation.
     */
    @Transactional
    public void releaseNextReservationForBook(Integer bookId) {
        Optional<Reservation> next = reservationRepository
                .findFirstByBook_BookIdAndStatusOrderByReservationDateAsc(
                        bookId, ReservationStatus.EN_ATTENTE);
        next.ifPresent(reservation -> {
            reservation.setStatus(ReservationStatus.DISPONIBLE);
            reservationRepository.save(reservation);
        });
    }

    /**
     * RG-04 : passe a EXPIREE toute reservation encore active dont la date
     * d'expiration est depassee. RG-06 est respectee : les reservations deja
     * ANNULEE, EXPIREE ou HONOREE ne sont jamais reprises.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void expireOutdatedReservations() {
        List<Reservation> outdated = reservationRepository
                .findByStatusInAndExpirationDateBefore(ACTIVE_STATUSES, LocalDateTime.now());
        outdated.forEach(reservation -> reservation.setStatus(ReservationStatus.EXPIREE));
        reservationRepository.saveAll(outdated);
    }

    /** RG-01 : un livre est indisponible des lors qu'il ne reste aucun exemplaire. */
    private boolean isUnavailable(Books book) {
        return book.getNoOfCopies() == null || book.getNoOfCopies() <= 0;
    }

    private Reservation findOrThrow(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "La reservation d'identifiant " + id + " n'existe pas."));
    }

    private ReservationResponseDto toDto(Reservation reservation) {
        return new ReservationResponseDto(
                reservation.getId(),
                reservation.getBook().getBookId(),
                reservation.getBook().getBookName(),
                reservation.getMember().getUserId(),
                reservation.getMember().getName(),
                reservation.getReservationDate(),
                reservation.getExpirationDate(),
                reservation.getStatus());
    }
}
