package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDto;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.RegleGestionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    /**
     * RG-03 : un adhérent ne peut pas dépasser 3 réservations actives simultanées.
     */
    private static final long MAX_RESERVATIONS_ACTIVES = 3;

    /**
     * RG-04 : dateExpiration = dateReservation + 7 jours.
     */
    private static final long DUREE_VALIDITE_EN_JOURS = 7;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    public ReservationResponseDto createReservation(ReservationRequestDto reservationDetails) {
        Books livre = booksRepository.findById(reservationDetails.getLivreId())
                .orElseThrow(() -> new NotFoundException("Book with id " + reservationDetails.getLivreId() + " does not exist."));
        Users adherent = usersRepository.findById(reservationDetails.getAdherentId())
                .orElseThrow(() -> new NotFoundException("User with id " + reservationDetails.getAdherentId() + " does not exist."));

        // RG-01 : on ne peut réserver qu'un livre indisponible.
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() >= 1) {
            throw new RegleGestionException("RG-01 : le livre \"" + livre.getBookName()
                    + "\" est disponible, il doit être emprunté et non réservé.");
        }

        // RG-02 : une seule réservation active par adhérent et par livre.
        if (reservationRepository.existsByAdherentUserIdAndLivreBookIdAndStatutIn(
                adherent.getUserId(), livre.getBookId(), StatutReservation.ACTIFS)) {
            throw new RegleGestionException("RG-02 : " + adherent.getName()
                    + " a déjà une réservation active sur le livre \"" + livre.getBookName() + "\".");
        }

        // RG-03 : 3 réservations actives au maximum.
        long reservationsActives = reservationRepository.countByAdherentUserIdAndStatutIn(
                adherent.getUserId(), StatutReservation.ACTIFS);
        if (reservationsActives >= MAX_RESERVATIONS_ACTIVES) {
            throw new RegleGestionException("RG-03 : " + adherent.getName() + " a déjà "
                    + MAX_RESERVATIONS_ACTIVES + " réservations actives, la limite est atteinte.");
        }

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);

        // dateReservation est générée par le serveur, jamais fournie par le client.
        LocalDateTime dateReservation = LocalDateTime.now();
        reservation.setDateReservation(dateReservation);
        // RG-04 : dateExpiration calculée côté serveur.
        reservation.setDateExpiration(dateReservation.plusDays(DUREE_VALIDITE_EN_JOURS));
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        return toResponseDto(reservationRepository.save(reservation));
    }

    public List<ReservationResponseDto> getAllReservations(StatutReservation statut, Integer adherentId) {
        List<Reservation> reservations;
        if (statut != null && adherentId != null) {
            reservations = reservationRepository.findByAdherentUserIdAndStatut(adherentId, statut);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }
        return toResponseDtoList(reservations);
    }

    public ReservationResponseDto getReservationById(Integer id) {
        return toResponseDto(findReservation(id));
    }

    public ReservationResponseDto cancelReservation(Integer id) {
        Reservation reservation = findReservation(id);

        // RG-06 : une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état.
        if (reservation.getStatut().estTerminal()) {
            throw new RegleGestionException("RG-06 : la réservation " + id + " est " + reservation.getStatut()
                    + ", elle ne peut plus changer d'état.");
        }
        // RG-05 : annulation possible seulement depuis EN_ATTENTE ou DISPONIBLE.
        if (!reservation.getStatut().estActif()) {
            throw new RegleGestionException("RG-05 : la réservation " + id + " est " + reservation.getStatut()
                    + ", seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        return toResponseDto(reservationRepository.save(reservation));
    }

    public void deleteReservation(Integer id) {
        reservationRepository.delete(findReservation(id));
    }

    public List<ReservationResponseDto> getExpiredReservations() {
        return toResponseDtoList(reservationRepository.findByStatut(StatutReservation.EXPIREE));
    }

    /**
     * Fait passer en EXPIREE les réservations actives dont la date d'expiration est dépassée.
     *
     * @return le nombre de réservations expirées.
     */
    public int expireOutdatedReservations() {
        List<Reservation> depassees = reservationRepository.findByStatutInAndDateExpirationBefore(
                StatutReservation.ACTIFS, LocalDateTime.now());
        depassees.forEach(reservation -> reservation.setStatut(StatutReservation.EXPIREE));
        reservationRepository.saveAll(depassees);
        return depassees.size();
    }

    private Reservation findReservation(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation with id " + id + " does not exist."));
    }

    private List<ReservationResponseDto> toResponseDtoList(List<Reservation> reservations) {
        return reservations.stream().map(this::toResponseDto).collect(Collectors.toList());
    }

    private ReservationResponseDto toResponseDto(Reservation reservation) {
        ReservationResponseDto dto = new ReservationResponseDto();
        dto.setId(reservation.getReservationId());
        dto.setLivreId(reservation.getLivre().getBookId());
        dto.setLivreNom(reservation.getLivre().getBookName());
        dto.setAdherentId(reservation.getAdherent().getUserId());
        dto.setAdherentNom(reservation.getAdherent().getName());
        dto.setDateReservation(reservation.getDateReservation());
        dto.setDateExpiration(reservation.getDateExpiration());
        dto.setStatut(reservation.getStatut());
        return dto;
    }
}
