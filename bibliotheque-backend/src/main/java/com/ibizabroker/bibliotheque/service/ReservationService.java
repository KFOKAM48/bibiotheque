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
import com.ibizabroker.bibliotheque.exceptions.BadRequestException;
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

    private static final int DUREE_VALIDITE_JOURS = 7;
    private static final int MAX_RESERVATIONS_ACTIVES = 3;

    // Une réservation est "active" si son statut est EN_ATTENTE ou DISPONIBLE
    private static final List<StatutReservation> STATUTS_ACTIFS =
            Arrays.asList(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);
    private static final List<StatutReservation> STATUTS_TERMINAUX =
            Arrays.asList(StatutReservation.ANNULEE, StatutReservation.EXPIREE, StatutReservation.HONOREE);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    public ReservationResponseDTO creerReservation(ReservationRequestDTO requestDTO) {
        validerChampsObligatoires(requestDTO);

        Books livre = booksRepository.findById(requestDTO.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec id " + requestDTO.getLivreId() + " introuvable."));

        Users adherent = usersRepository.findById(requestDTO.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Adhérent avec id " + requestDTO.getAdherentId() + " introuvable."));

        // RG-01 : on ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() == null || livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 : le livre \"" + livre.getBookName() + "\" est disponible, il ne peut pas être réservé.");
        }

        // RG-02 : un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        List<Reservation> reservationsExistantes = reservationRepository
                .findByLivre_BookIdAndAdherent_UserIdAndStatutIn(
                        livre.getBookId(), adherent.getUserId(), STATUTS_ACTIFS);
        if (!reservationsExistantes.isEmpty()) {
            throw new ConflictException(
                    "RG-02 : cet adhérent a déjà une réservation active sur ce livre.");
        }

        // RG-03 : un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long nbReservationsActives = reservationRepository
                .countByAdherent_UserIdAndStatutIn(adherent.getUserId(), STATUTS_ACTIFS);
        if (nbReservationsActives >= MAX_RESERVATIONS_ACTIVES) {
            throw new ConflictException(
                    "RG-03 : cet adhérent a déjà atteint la limite de " + MAX_RESERVATIONS_ACTIVES
                            + " réservations actives simultanées.");
        }

        // RG-04 : dateExpiration = dateReservation + 7 jours, calculée côté serveur
        Date maintenant = new Date();
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(calculerDateExpiration(maintenant));
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        Reservation sauvegardee = reservationRepository.save(reservation);
        return versDTO(sauvegardee);
    }

    public List<ReservationResponseDTO> listerReservations(StatutReservation statut, Integer adherentId) {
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

    public ReservationResponseDTO consulterReservation(Integer id) {
        return versDTO(trouverParId(id));
    }

    public ReservationResponseDTO annulerReservation(Integer id) {
        Reservation reservation = trouverParId(id);

        // RG-06 : une réservation terminale ne peut plus changer d'état
        if (STATUTS_TERMINAUX.contains(reservation.getStatut())) {
            throw new ConflictException(
                    "RG-06 : une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état.");
        }

        // RG-05 : une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ConflictException(
                    "RG-05 : seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée (statut actuel : "
                            + reservation.getStatut() + ").");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation sauvegardee = reservationRepository.save(reservation);
        return versDTO(sauvegardee);
    }

    public void supprimerReservation(Integer id) {
        Reservation reservation = trouverParId(id);
        reservationRepository.delete(reservation);
    }

    private Reservation trouverParId(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec id " + id + " introuvable."));
    }

    private void validerChampsObligatoires(ReservationRequestDTO requestDTO) {
        boolean livreManquant = requestDTO == null || requestDTO.getLivreId() == null;
        boolean adherentManquant = requestDTO == null || requestDTO.getAdherentId() == null;

        if (livreManquant && adherentManquant) {
            throw new BadRequestException("Les champs livreId et adherentId sont obligatoires.");
        }
        if (livreManquant) {
            throw new BadRequestException("Le champ livreId est obligatoire.");
        }
        if (adherentManquant) {
            throw new BadRequestException("Le champ adherentId est obligatoire.");
        }
    }

    private Date calculerDateExpiration(Date dateReservation) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(dateReservation);
        calendar.add(Calendar.DATE, DUREE_VALIDITE_JOURS);
        return calendar.getTime();
    }

    private ReservationResponseDTO versDTO(Reservation reservation) {
        return ReservationResponseDTO.builder()
                .id(reservation.getId())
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
