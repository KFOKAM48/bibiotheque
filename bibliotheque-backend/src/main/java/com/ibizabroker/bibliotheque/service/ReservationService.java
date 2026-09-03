package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Calendar;
import java.util.Date;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private BooksRepository booksRepository;

    public Reservation creerReservation(Integer livreId, Integer adherentId) {

    Books livre = booksRepository.findById(livreId)
        .orElseThrow(() -> new NotFoundException("Livre avec id " + livreId + " introuvable."));

    if (livre.getNoOfCopies() > 0) {
        throw new ConflictException("RG-01 : ce livre est disponible, la réservation est refusée.");
    }

    List<StatutReservation> statutsActifs = Arrays.asList(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);

    List<Reservation> reservationsSurCeLivre = reservationRepository
        .findByAdherentIdAndLivreIdAndStatutIn(adherentId, livreId, statutsActifs);
    if (!reservationsSurCeLivre.isEmpty()) {
        throw new ConflictException("RG-02 : une réservation active existe déjà pour cet adhérent sur ce livre.");
    }

    List<Reservation> toutesReservationsActives = reservationRepository
        .findByAdherentIdAndStatutIn(adherentId, statutsActifs);
    if (toutesReservationsActives.size() >= 3) {
        throw new ConflictException("RG-03 : cet adhérent a déjà 3 réservations actives.");
    }

    Reservation reservation = new Reservation();
    reservation.setLivreId(livreId);
    reservation.setAdherentId(adherentId);
    reservation.setStatut(StatutReservation.EN_ATTENTE);

    Date maintenant = new Date();
    reservation.setDateReservation(maintenant);

    Calendar calendar = Calendar.getInstance();
    calendar.setTime(maintenant);
    calendar.add(Calendar.DAY_OF_MONTH, 7);
    reservation.setDateExpiration(calendar.getTime());

    return reservationRepository.save(reservation);
    }
    public Reservation annulerReservation(Integer id) {

    Reservation reservation = reservationRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));

    if (reservation.getStatut() != StatutReservation.EN_ATTENTE
        && reservation.getStatut() != StatutReservation.DISPONIBLE) {
        throw new ConflictException("RG-05/RG-06 : cette réservation ne peut plus être annulée (statut actuel : " + reservation.getStatut() + ").");
    }

    reservation.setStatut(StatutReservation.ANNULEE);
    return reservationRepository.save(reservation);
    }

    public List<Reservation> listerToutes() {
    return reservationRepository.findAll();
    }

    public Reservation trouverParId(Integer id) {
    return reservationRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
    }

    public void supprimer(Integer id) {
    Reservation reservation = trouverParId(id);
    reservationRepository.delete(reservation);
    }
}