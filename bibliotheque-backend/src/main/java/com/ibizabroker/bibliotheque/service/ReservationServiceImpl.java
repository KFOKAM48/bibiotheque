package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Statut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.ReservationConflictException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


@Service
public class ReservationServiceImpl implements ReservationService {

    private static final List<Statut> STATUTS_ACTIFS = List.of(Statut.EN_ATTENTE, Statut.DISPONIBLE);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Override
    public ReservationResponseDTO create(ReservationRequestDTO requestDTO) {
        Books livre = booksRepository.findById(requestDTO.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre " + requestDTO.getLivreId() + " introuvable"));
        Users adherent = usersRepository.findById(requestDTO.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent " + requestDTO.getAdherentId() + " introuvable"));

        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ReservationConflictException(
                    "le livre \"" + livre.getBookName() + "\" est disponible, la réservation est refusée.");
        }

        if (reservationRepository.existsByLivreIdAndAdherentIdAndStatutIn(
                requestDTO.getLivreId(), requestDTO.getAdherentId(), STATUTS_ACTIFS)) {
            throw new ReservationConflictException(
                    "cet adhérent a déjà une réservation active sur ce livre.Un adhérent ne peut avoir qu’une seule réservation active sur un\n" +
                            "même livre");
        }

        if (reservationRepository.countByAdherentIdAndStatutIn(requestDTO.getAdherentId(), STATUTS_ACTIFS) >= 3) {
            throw new ReservationConflictException(
                    "cet adhérent a déjà 3 réservations actives, la limite est atteinte.Un adhérent ne peut pas dépasser 3 réservations actives\n" +
                            "simultanées");
        }

        Reservation reservation = new Reservation();
        reservation.setLivreId(requestDTO.getLivreId());
        reservation.setAdherentId(requestDTO.getAdherentId());
        LocalDateTime maintenant = LocalDateTime.now();
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(maintenant.plusDays(7));
        reservation.setStatut(Statut.EN_ATTENTE);

        Reservation saved = reservationRepository.save(reservation);
        return toDto(saved, livre, adherent);
    }

    @Override
    public List<ReservationResponseDTO> findAll(Statut statut, Integer adherentId) {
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
        return reservations.stream().map(this::toDto).toList();
    }

    @Override
    public ReservationResponseDTO findById(Integer id) {
        Reservation reservation = getOrThrow(id);
        return toDto(reservation);
    }

    @Override
    public ReservationResponseDTO annuler(Integer id) {
        Reservation reservation = getOrThrow(id);

        if (reservation.getStatut() != Statut.EN_ATTENTE && reservation.getStatut() != Statut.DISPONIBLE) {
            String regle = (reservation.getStatut() == Statut.ANNULEE) ? "Ce LIivre est a remettre dans les 7 jours apres cette demande" : "Une reservation ANNULLE/EXPIREE/HONOREE ne peut changer d'etat";
            throw new ReservationConflictException(
                    regle + ": seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée (statut actuel: "
                            + reservation.getStatut() + ").");
        }

        reservation.setStatut(Statut.ANNULEE);
        Reservation saved = reservationRepository.save(reservation);
        return toDto(saved);
    }

    @Override
    public void delete(Integer id) {
        if (!reservationRepository.existsById(id)) {
            throw new NotFoundException("Réservation " + id + " introuvable");
        }
        reservationRepository.deleteById(id);
    }

    @Override
    public List<ReservationResponseDTO> findExpirees() {
        return reservationRepository.findByStatut(Statut.EXPIREE).stream().map(this::toDto).toList();
    }

    private Reservation getOrThrow(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation " + id + " introuvable"));
    }

    private ReservationResponseDTO toDto(Reservation r) {
        Books livre = booksRepository.findById(r.getLivreId()).orElse(null);
        Users adherent = usersRepository.findById(r.getAdherentId()).orElse(null);
        return toDto(r, livre, adherent);
    }

    private ReservationResponseDTO toDto(Reservation r, Books livre, Users adherent) {
        return ReservationResponseDTO.builder()
                .id(r.getId())
                .livreId(r.getLivreId())
                .livreName(livre != null ? livre.getBookName() : null)
                .adherentId(r.getAdherentId())
                .adherentUsername(adherent != null ? adherent.getUsername() : null)
                .dateReservation(r.getDateReservation())
                .dateExpiration(r.getDateExpiration())
                .statut(r.getStatut())
                .build();
    }
}
