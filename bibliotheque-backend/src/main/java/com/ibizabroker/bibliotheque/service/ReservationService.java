package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.enums.StatusReservation;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.InvalidRequestException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final int EXPIRATION_DAYS = 7;
    private static final int MAX_RESERVATIONS_ACTIVES = 3;
    private static final List<StatusReservation> STATUTS_ACTIFS =
            List.of(StatusReservation.EN_ATTENTE, StatusReservation.DISPONIBLE);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    public ReservationResponseDTO creerReservation(ReservationRequestDTO requestDTO) {
        if (requestDTO.getLivreId() == null) {
            throw new InvalidRequestException("livreId est obligatoire");
        }
        if (requestDTO.getAdherentId() == null) {
            throw new InvalidRequestException("adherentId est obligatoire");
        }

        Books livre = booksRepository.findById(requestDTO.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre introuvable: " + requestDTO.getLivreId()));
        Users adherent = usersRepository.findById(requestDTO.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent introuvable: " + requestDTO.getAdherentId()));

        if (livre.getNoOfCopies() > 0) {
            throw new BusinessRuleException("RG-01: le livre \"" + livre.getBookName() + "\" est disponible, la réservation est refusée");
        }

        boolean dejaReserve = !reservationRepository
                .findByAdherentIdAndLivreIdAndStatutIn(adherent.getUserId(), livre.getBookId(), STATUTS_ACTIFS)
                .isEmpty();
        if (dejaReserve) {
            throw new BusinessRuleException("RG-02: cet adhérent a déjà une réservation active sur ce livre");
        }

        int reservationsActives = reservationRepository
                .findByAdherentIdAndStatutIn(adherent.getUserId(), STATUTS_ACTIFS)
                .size();
        if (reservationsActives >= MAX_RESERVATIONS_ACTIVES) {
            throw new BusinessRuleException("RG-03: cet adhérent a déjà " + MAX_RESERVATIONS_ACTIVES + " réservations actives");
        }

        Date maintenant = new Date();
        Reservation reservation = new Reservation();
        reservation.setLivreId(livre.getBookId());
        reservation.setAdherentId(adherent.getUserId());
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(calculerDateExpiration(maintenant));
        reservation.setStatut(StatusReservation.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return versDTO(saved, livre, adherent);
    }

    public List<ReservationResponseDTO> listerReservations(StatusReservation statut, Integer adherentId) {
        List<Reservation> reservations;
        if (statut != null && adherentId != null) {
            reservations = reservationRepository.findByAdherentIdAndStatut(adherentId, statut);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }
        return reservations.stream().map(this::versDTO).collect(Collectors.toList());
    }

    public ReservationResponseDTO consulter(Integer id) {
        return versDTO(getOuLeve(id));
    }

    public ReservationResponseDTO annuler(Integer id) {
        Reservation reservation = getOuLeve(id);

        if (reservation.getStatut() != StatusReservation.EN_ATTENTE
                && reservation.getStatut() != StatusReservation.DISPONIBLE) {
            throw new BusinessRuleException(
                    "RG-05: une réservation " + reservation.getStatut() + " ne peut plus être annulée");
        }

        reservation.setStatut(StatusReservation.ANNULEE);
        return versDTO(reservationRepository.save(reservation));
    }

    public void supprimer(Integer id) {
        reservationRepository.delete(getOuLeve(id));
    }

    public List<ReservationResponseDTO> listerReservationsExpirees() {
        return listerReservations(StatusReservation.EXPIREE, null);
    }

    @Scheduled(fixedRate = 60_000)
    public void expirerReservationsPerimees() {
        List<Reservation> perimees = reservationRepository
                .findByStatutInAndDateExpirationBefore(STATUTS_ACTIFS, new Date());
        perimees.forEach(r -> r.setStatut(StatusReservation.EXPIREE));
        reservationRepository.saveAll(perimees);
    }

    private Reservation getOuLeve(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation introuvable: " + id));
    }

    private Date calculerDateExpiration(Date dateReservation) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(dateReservation);
        calendar.add(Calendar.DATE, EXPIRATION_DAYS);
        return calendar.getTime();
    }

    private ReservationResponseDTO versDTO(Reservation reservation) {
        Books livre = booksRepository.findById(reservation.getLivreId()).orElse(null);
        Users adherent = usersRepository.findById(reservation.getAdherentId()).orElse(null);
        return versDTO(reservation, livre, adherent);
    }

    private ReservationResponseDTO versDTO(Reservation reservation, Books livre, Users adherent) {
        ReservationResponseDTO dto = new ReservationResponseDTO();
        dto.setId(reservation.getReservationId());
        dto.setLivreId(reservation.getLivreId());
        dto.setLivreName(livre != null ? livre.getBookName() : null);
        dto.setAdherentId(reservation.getAdherentId());
        dto.setAdherentUsername(adherent != null ? adherent.getUsername() : null);
        dto.setDateReservation(reservation.getDateReservation());
        dto.setDateExpiration(reservation.getDateExpiration());
        dto.setStatut(reservation.getStatut());
        return dto;
    }
}
