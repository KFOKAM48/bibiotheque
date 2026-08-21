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
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final int MAX_RESERVATIONS_ACTIVES = 3;
    private static final long DUREE_VALIDITE_JOURS = 7;

    // Une réservation est "active" si son statut est EN_ATTENTE ou DISPONIBLE
    private static final List<StatutReservation> STATUTS_ACTIFS =
            Arrays.asList(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    public ReservationResponseDto creerReservation(ReservationRequestDto requestDto) {
        Books livre = booksRepository.findById(requestDto.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + requestDto.getLivreId() + " introuvable."));

        Users adherent = usersRepository.findById(requestDto.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec id " + requestDto.getAdherentId() + " introuvable."));

        // RG-01 : on ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new BusinessRuleException(
                    "RG-01 : le livre \"" + livre.getBookName() + "\" est disponible, la réservation est refusée.");
        }

        // RG-02 : une seule réservation active par adhérent sur un même livre
        boolean dejaReserveParCetAdherent = !reservationRepository
                .findByLivre_BookIdAndAdherent_UserIdAndStatutIn(livre.getBookId(), adherent.getUserId(), STATUTS_ACTIFS)
                .isEmpty();
        if (dejaReserveParCetAdherent) {
            throw new BusinessRuleException(
                    "RG-02 : cet adhérent a déjà une réservation active sur ce livre.");
        }

        // RG-03 : maximum 3 réservations actives simultanées par adhérent
        int reservationsActives = reservationRepository
                .findByAdherent_UserIdAndStatutIn(adherent.getUserId(), STATUTS_ACTIFS)
                .size();
        if (reservationsActives >= MAX_RESERVATIONS_ACTIVES) {
            throw new BusinessRuleException(
                    "RG-03 : cet adhérent a déjà " + MAX_RESERVATIONS_ACTIVES + " réservations actives, la limite est atteinte.");
        }

        // RG-04 : dateReservation et dateExpiration générées côté serveur
        LocalDateTime maintenant = LocalDateTime.now();

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(maintenant.plusDays(DUREE_VALIDITE_JOURS));
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        return toDto(reservationRepository.save(reservation));
    }

    public List<ReservationResponseDto> lister(StatutReservation statut, Integer adherentId) {
        List<Reservation> reservations;
        if (statut != null && adherentId != null) {
            reservations = reservationRepository.findByStatutAndAdherent_UserId(statut, adherentId);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherent_UserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }
        return reservations.stream().map(this::toDto).collect(Collectors.toList());
    }

    public ReservationResponseDto consulter(Integer id) {
        return toDto(getOrThrow(id));
    }

    public ReservationResponseDto annuler(Integer id) {
        Reservation reservation = getOrThrow(id);

        // RG-05 / RG-06 : seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée ;
        // ANNULEE, EXPIREE et HONOREE sont des états terminaux
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new BusinessRuleException(
                    "RG-05 : la réservation est déjà " + reservation.getStatut() + ", elle ne peut plus être annulée.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        return toDto(reservationRepository.save(reservation));
    }

    public void supprimer(Integer id) {
        reservationRepository.delete(getOrThrow(id));
    }

    private Reservation getOrThrow(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
    }

    private ReservationResponseDto toDto(Reservation reservation) {
        return ReservationResponseDto.builder()
                .reservationId(reservation.getReservationId())
                .livreId(reservation.getLivre().getBookId())
                .livreNom(reservation.getLivre().getBookName())
                .adherentId(reservation.getAdherent().getUserId())
                .adherentNom(reservation.getAdherent().getName())
                .dateReservation(reservation.getDateReservation())
                .dateExpiration(reservation.getDateExpiration())
                .statut(reservation.getStatut())
                .build();
    }
}