package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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
    @Autowired
    private UsersRepository usersRepository;

    private boolean estBibliothecaire(Authentication authentication) {
        for (GrantedAuthority a : authentication.getAuthorities()) {
            if (a.getAuthority().equals("ROLE_Admin")) {
                return true;
            }
        }
        return false;
    }

    private Integer idDeLUtilisateurConnecte(Authentication authentication) {
        String username = authentication.getName();
        Users user = usersRepository.findByUsername(username)
    .orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
return user.getUserId();
    }

    public Integer resoudreAdherentId(Authentication authentication, Integer adherentIdEnvoye) {
        if (estBibliothecaire(authentication)) {
            return adherentIdEnvoye;
        }
        return idDeLUtilisateurConnecte(authentication);
    }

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

    public Reservation annulerReservationSecurise(Integer id, Authentication authentication) {
        Reservation reservation = trouverParIdSecurise(id, authentication);
        return annulerReservation(id);
    }

    public List<Reservation> listerToutes() {
        return reservationRepository.findAll();
    }

    public List<Reservation> listerSecurise(Authentication authentication) {
        if (estBibliothecaire(authentication)) {
            return reservationRepository.findAll();
        }
        Integer adherentId = idDeLUtilisateurConnecte(authentication);
        return reservationRepository.findByAdherentId(adherentId);
    }

    public Reservation trouverParId(Integer id) {
        return reservationRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
    }

    public Reservation trouverParIdSecurise(Integer id, Authentication authentication) {
        Reservation reservation = trouverParId(id);
        if (!estBibliothecaire(authentication)) {
            Integer adherentId = idDeLUtilisateurConnecte(authentication);
            if (!reservation.getAdherentId().equals(adherentId)) {
                throw new org.springframework.security.access.AccessDeniedException("RS-03 : cette réservation ne vous appartient pas.");
            }
        }
        return reservation;
    }

    public void supprimer(Integer id) {
        Reservation reservation = trouverParId(id);
        reservationRepository.delete(reservation);
    }
}