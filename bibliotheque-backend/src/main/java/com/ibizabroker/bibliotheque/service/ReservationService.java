package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Calendar;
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

    public ReservationResponse createReservation(ReservationRequest request) {
        Books book = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Book with id " + request.getLivreId() + " does not exist."));

        usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("User with id " + request.getAdherentId() + " does not exist."));

        if (book.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01: Cannot reserve an available book.");
        }

        List<StatutReservation> activeStatuts = new ArrayList<>();
        activeStatuts.add(StatutReservation.EN_ATTENTE);
        activeStatuts.add(StatutReservation.DISPONIBLE);

        if (reservationRepository.existsByAdherentIdAndLivreIdAndStatutIn(
                request.getAdherentId(), request.getLivreId(), activeStatuts)) {
            throw new ConflictException("RG-02: User already has an active reservation for this book.");
        }

        long activeCount = reservationRepository.countByAdherentIdAndStatutIn(request.getAdherentId(), activeStatuts);
        if (activeCount >= 3) {
            throw new ConflictException("RG-03: User cannot have more than 3 active reservations.");
        }

        Reservation reservation = new Reservation();
        reservation.setLivreId(request.getLivreId());
        reservation.setAdherentId(request.getAdherentId());
        reservation.setDateReservation(new Date());

        Calendar c = Calendar.getInstance();
        c.setTime(reservation.getDateReservation());
        c.add(Calendar.DATE, 7);
        reservation.setDateExpiration(c.getTime());

        reservation.setStatut(StatutReservation.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return mapToResponse(saved);
    }

    public List<ReservationResponse> getAllReservations(Integer adherentId, StatutReservation statut) {
        List<Reservation> reservations;

        if (adherentId != null && statut != null) {
            List<StatutReservation> statuts = new ArrayList<>();
            statuts.add(statut);
            reservations = reservationRepository.findByAdherentIdAndStatutIn(adherentId, statuts);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentIdAndStatutIn(adherentId, getAllActiveStatuts());
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else {
            reservations = reservationRepository.findAll();
        }

        return reservations.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public ReservationResponse getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation with id " + id + " does not exist."));
        return mapToResponse(reservation);
    }

    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation with id " + id + " does not exist."));

        StatutReservation currentStatut = reservation.getStatut();
        if (currentStatut == StatutReservation.ANNULEE
                || currentStatut == StatutReservation.EXPIREE
                || currentStatut == StatutReservation.HONOREE) {
            throw new ConflictException("RG-06: Reservation with status " + currentStatut + " cannot be cancelled.");
        }

        if (currentStatut != StatutReservation.EN_ATTENTE && currentStatut != StatutReservation.DISPONIBLE) {
            throw new ConflictException("RG-05: Reservation can only be cancelled if status is EN_ATTENTE or DISPONIBLE.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return mapToResponse(saved);
    }

    public void deleteReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation with id " + id + " does not exist."));
        reservationRepository.delete(reservation);
    }

    private ReservationResponse mapToResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setReservationId(reservation.getReservationId());
        response.setLivreId(reservation.getLivreId());
        response.setAdherentId(reservation.getAdherentId());
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());
        return response;
    }

    private List<StatutReservation> getAllActiveStatuts() {
        List<StatutReservation> active = new ArrayList<>();
        active.add(StatutReservation.EN_ATTENTE);
        active.add(StatutReservation.DISPONIBLE);
        return active;
    }
}
