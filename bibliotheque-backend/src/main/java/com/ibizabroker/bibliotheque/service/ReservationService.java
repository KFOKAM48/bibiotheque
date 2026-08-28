package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationCreateDTO;
import com.ibizabroker.bibliotheque.dto.ReservationDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BadRequestException;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final List<StatutReservation> STATUTS_ACTIFS =
            Arrays.asList(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);

    private static final int LIMITE_RESERVATIONS_ACTIVES = 3;
    private static final int DUREE_EXPIRATION_JOURS = 7;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    public ReservationDTO creer(ReservationCreateDTO dto) {
        // Validation d'entrée -> 400
        if (dto.getLivreId() == null) {
            throw new BadRequestException("livreId est obligatoire");
        }
        if (dto.getAdherentId() == null) {
            throw new BadRequestException("adherentId est obligatoire");
        }

        // Existence -> 404
        Books livre = booksRepository.findById(dto.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + dto.getLivreId() + " introuvable"));

        Users adherent = usersRepository.findById(dto.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec id " + dto.getAdherentId() + " introuvable"));

        // RG-01 : on ne réserve qu'un livre indisponible
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01: le livre est disponible, la réservation est refusée");
        }

        // RG-02 : une seule réservation active par (adhérent, livre)
        List<Reservation> existantes = reservationRepository
                .findByAdherent_UserIdAndLivre_BookIdAndStatutIn(dto.getAdherentId(), dto.getLivreId(), STATUTS_ACTIFS);
        if (!existantes.isEmpty()) {
            throw new ConflictException("RG-02: l'adhérent a déjà une réservation active sur ce livre");
        }

        // RG-03 : max 3 réservations actives simultanées, tous livres confondus
        List<Reservation> actives = reservationRepository
                .findByAdherent_UserIdAndStatutIn(dto.getAdherentId(), STATUTS_ACTIFS);
        if (actives.size() >= LIMITE_RESERVATIONS_ACTIVES) {
            throw new ConflictException("RG-03: l'adhérent a atteint la limite de " + LIMITE_RESERVATIONS_ACTIVES + " réservations actives");
        }

        // RG-04 : dates calculées côté serveur, jamais fournies par le client
        Date maintenant = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(maintenant);
        cal.add(Calendar.DAY_OF_MONTH, DUREE_EXPIRATION_JOURS);

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(cal.getTime());
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        Reservation sauvegardee = reservationRepository.save(reservation);
        return versDTO(sauvegardee);
    }

    public List<ReservationDTO> lister(StatutReservation statut, Integer adherentId) {
        List<Reservation> resultats;

        if (statut != null && adherentId != null) {
            resultats = reservationRepository.findByAdherent_UserIdAndStatut(adherentId, statut);
        } else if (statut != null) {
            resultats = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            resultats = reservationRepository.findByAdherent_UserId(adherentId);
        } else {
            resultats = reservationRepository.findAll();
        }

        return resultats.stream().map(this::versDTO).collect(Collectors.toList());
    }

    public ReservationDTO consulter(Integer id) {
        Reservation reservation = trouverOuLever(id);
        return versDTO(reservation);
    }

    public ReservationDTO annuler(Integer id) {
        Reservation reservation = trouverOuLever(id);

        // RG-05 : seules EN_ATTENTE ou DISPONIBLE peuvent être annulées
        // RG-06 : ANNULEE, EXPIREE, HONOREE sont des états finaux
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.DISPONIBLE) {
            throw new ConflictException("RG-05: seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée (statut actuel: " + reservation.getStatut() + ")");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation sauvegardee = reservationRepository.save(reservation);
        return versDTO(sauvegardee);
    }

    public void supprimer(Integer id) {
        Reservation reservation = trouverOuLever(id);
        reservationRepository.delete(reservation);
    }

    private Reservation trouverOuLever(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable"));
    }

    private ReservationDTO versDTO(Reservation r) {
        ReservationDTO dto = new ReservationDTO();
        dto.setId(r.getId());
        dto.setLivreId(r.getLivre().getBookId());
        dto.setLivreNom(r.getLivre().getBookName());
        dto.setAdherentId(r.getAdherent().getUserId());
        dto.setAdherentUsername(r.getAdherent().getUsername());
        dto.setDateReservation(r.getDateReservation());
        dto.setDateExpiration(r.getDateExpiration());
        dto.setStatut(r.getStatut());
        return dto;
    }
}