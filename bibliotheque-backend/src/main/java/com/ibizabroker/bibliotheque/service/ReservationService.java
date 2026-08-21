package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    // Une reservation est "active" si EN_ATTENTE ou DISPONIBLE (definition
    // donnee explicitement par le sujet, utilisee pour RG-02 et RG-03).
    private static final List<StatutReservation> STATUTS_ACTIFS =
            Arrays.asList(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);

    private static final int MAX_RESERVATIONS_ACTIVES = 3; // RG-03
    private static final int DUREE_VALIDITE_JOURS = 7;      // RG-04

    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private BooksRepository booksRepository;
    @Autowired
    private UsersRepository usersRepository;

    public ReservationResponseDTO creer(ReservationRequestDTO requete) {
        Books livre = booksRepository.findById(requete.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre " + requete.getLivreId() + " introuvable."));
        Users adherent = usersRepository.findById(requete.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adherent " + requete.getAdherentId() + " introuvable."));

        // RG-01 : on ne peut reserver qu'un livre indisponible (noOfCopies == 0).
        // Reserver un livre disponible est refuse.
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 violee : le livre \"" + livre.getBookName() + "\" est disponible (" +
                    livre.getNoOfCopies() + " exemplaire(s)), la reservation est refusee.");
        }

        // RG-02 : un adherent ne peut avoir qu'une seule reservation active
        // sur un meme livre.
        reservationRepository
                .findFirstByAdherent_UserIdAndLivre_BookIdAndStatutIn(
                        adherent.getUserId(), livre.getBookId(), STATUTS_ACTIFS)
                .ifPresent(r -> {
                    throw new ConflictException(
                            "RG-02 violee : une reservation active existe deja pour cet adherent sur ce livre.");
                });

        // RG-03 : un adherent ne peut pas depasser 3 reservations actives
        // simultanees, tous livres confondus.
        long actives = reservationRepository.countByAdherent_UserIdAndStatutIn(adherent.getUserId(), STATUTS_ACTIFS);
        if (actives >= MAX_RESERVATIONS_ACTIVES) {
            throw new ConflictException(
                    "RG-03 violee : l'adherent a deja " + MAX_RESERVATIONS_ACTIVES + " reservations actives.");
        }

        // RG-04 : dateExpiration = dateReservation + 7 jours, calculee ici,
        // jamais fournie par le client (absente meme du DTO d'entree).
        Date maintenant = new Date();
        Calendar calendrier = Calendar.getInstance();
        calendrier.setTime(maintenant);
        calendrier.add(Calendar.DATE, DUREE_VALIDITE_JOURS);

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(calendrier.getTime());
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        return versDTO(reservationRepository.save(reservation));
    }

    public List<ReservationResponseDTO> lister(StatutReservation statut, Integer adherentId) {
        List<Reservation> reservations;
        if (statut != null && adherentId != null) {
            reservations = reservationRepository.findByAdherent_UserIdAndStatut(adherentId, statut);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherent_UserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }
        return reservations.stream().map(this::versDTO).collect(Collectors.toList());
    }

    public ReservationResponseDTO consulter(Integer id) {
        return versDTO(trouverOuThrow(id));
    }

    public ReservationResponseDTO annuler(Integer id) {
        Reservation reservation = trouverOuThrow(id);

        // RG-05 : annulation possible seulement si EN_ATTENTE ou DISPONIBLE.
        // RG-06 : ANNULEE / EXPIREE / HONOREE sont des etats terminaux -- la
        // meme condition suffit a les proteger, puisqu'aucun des 3 n'est
        // EN_ATTENTE ni DISPONIBLE.
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE
                && reservation.getStatut() != StatutReservation.DISPONIBLE) {
            throw new ConflictException(
                    "RG-05 violee : impossible d'annuler une reservation au statut " + reservation.getStatut() + ".");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        return versDTO(reservationRepository.save(reservation));
    }

    public void supprimer(Integer id) {
        reservationRepository.delete(trouverOuThrow(id));
    }

    private Reservation trouverOuThrow(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation " + id + " introuvable."));
    }

    // Seul point de conversion entite -> DTO : l'entite Reservation ne sort
    // jamais de cette classe (exigence "DTO" du sujet).
    private ReservationResponseDTO versDTO(Reservation r) {
        return ReservationResponseDTO.builder()
                .id(r.getId())
                .livreId(r.getLivre().getBookId())
                .livreNom(r.getLivre().getBookName())
                .adherentId(r.getAdherent().getUserId())
                .adherentNom(r.getAdherent().getName())
                .dateReservation(r.getDateReservation())
                .dateExpiration(r.getDateExpiration())
                .statut(r.getStatut())
                .build();
    }
}
