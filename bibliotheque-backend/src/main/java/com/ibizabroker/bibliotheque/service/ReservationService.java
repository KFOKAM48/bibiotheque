package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    private ReservationResponseDTO toResponseDTO(Reservation reservation) {

        ReservationResponseDTO response = new ReservationResponseDTO();

        response.setId(reservation.getId());
        response.setLivreId(reservation.getLivre().getBookId());
        response.setAdherentId(reservation.getAdherent().getUserId());
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());

        return response;
    }

    public ReservationResponseDTO createReservation(ReservationRequestDTO request) {

        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() ->
                        new NotFoundException(
                                "Livre avec l'identifiant "
                                        + request.getLivreId()
                                        + " introuvable"
                        )
                );

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() ->
                        new NotFoundException(
                                "Adhérent avec l'identifiant "
                                        + request.getAdherentId()
                                        + " introuvable"
                        )
                );

        // RG-01
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 : le livre est disponible et ne peut pas être réservé"
            );
        }

        List<ReservationStatus> statutsActifs = Arrays.asList(
                ReservationStatus.EN_ATTENTE,
                ReservationStatus.DISPONIBLE
        );

        // RG-02
        if (reservationRepository
                .findByLivreAndAdherentAndStatutIn(
                        livre,
                        adherent,
                        statutsActifs
                )
                .isPresent()) {

            throw new ConflictException(
                    "RG-02 : l'adhérent possède déjà une réservation active pour ce livre"
            );
        }

        // RG-03
        List<Reservation> reservationsActives =
                reservationRepository.findByAdherentAndStatutIn(
                        adherent,
                        statutsActifs
                );

        if (reservationsActives.size() >= 3) {
            throw new ConflictException(
                    "RG-03 : l'adhérent possède déjà 3 réservations actives"
            );
        }

        // RG-04
        Date dateReservation = new Date();

        Date dateExpiration = new Date(
                dateReservation.getTime()
                        + (7L * 24 * 60 * 60 * 1000)
        );

        Reservation reservation = new Reservation();

        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(dateReservation);
        reservation.setDateExpiration(dateExpiration);
        reservation.setStatut(ReservationStatus.EN_ATTENTE);

        Reservation savedReservation =
                reservationRepository.save(reservation);

        return toResponseDTO(savedReservation);
    }

    public List<ReservationResponseDTO> getReservations(
            ReservationStatus statut,
            Integer adherentId) {

        List<Reservation> reservations;

        if (statut != null && adherentId != null) {

            Users adherent = usersRepository.findById(adherentId)
                    .orElseThrow(() ->
                            new NotFoundException(
                                    "Adhérent avec l'identifiant "
                                            + adherentId
                                            + " introuvable"
                            )
                    );

            reservations = reservationRepository
                    .findByAdherentAndStatut(adherent, statut);

        } else if (statut != null) {

            reservations = reservationRepository.findByStatut(statut);

        } else if (adherentId != null) {

            Users adherent = usersRepository.findById(adherentId)
                    .orElseThrow(() ->
                            new NotFoundException(
                                    "Adhérent avec l'identifiant "
                                            + adherentId
                                            + " introuvable"
                            )
                    );

            reservations = reservationRepository.findByAdherent(adherent);

        } else {

            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public ReservationResponseDTO getReservationById(Integer id) {

        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Réservation avec l'identifiant "
                                        + id
                                        + " introuvable"
                        )
                );

        return toResponseDTO(reservation);
    }

    public ReservationResponseDTO cancelReservation(Integer id) {

        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Réservation avec l'identifiant "
                                        + id
                                        + " introuvable"
                        )
                );

        // RG-05 + RG-06
        if (reservation.getStatut() != ReservationStatus.EN_ATTENTE
                && reservation.getStatut() != ReservationStatus.DISPONIBLE) {

            throw new ConflictException(
                    "RG-05 : une réservation avec le statut "
                            + reservation.getStatut()
                            + " ne peut pas être annulée"
            );
        }

        reservation.setStatut(ReservationStatus.ANNULEE);

        Reservation updatedReservation =
                reservationRepository.save(reservation);

        return toResponseDTO(updatedReservation);
    }

    public void deleteReservation(Integer id) {

        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Réservation avec l'identifiant "
                                        + id
                                        + " introuvable"
                        )
                );

        reservationRepository.delete(reservation);
    }
}