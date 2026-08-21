package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BadRequestException;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final int MAX_RESERVATIONS_ACTIVES = 3;
    private static final long DUREE_EXPIRATION_JOURS = 7;
    private static final List<ReservationStatut> STATUTS_ACTIFS =
            List.of(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Transactional
    public ReservationResponse creerReservation(ReservationRequest request) {
        if (request.getLivreId() == null) {
            throw new BadRequestException("livreId est obligatoire");
        }
        if (request.getAdherentId() == null) {
            throw new BadRequestException("adherentId est obligatoire");
        }

        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + request.getLivreId() + " n'existe pas."));
        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adherent avec id " + request.getAdherentId() + " n'existe pas."));

        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 : le livre \"" + livre.getBookName() + "\" est disponible, il ne peut pas etre reserve.");
        }

        if (reservationRepository.existsByLivreAndAdherentAndStatutIn(livre, adherent, STATUTS_ACTIFS)) {
            throw new ConflictException(
                    "RG-02 : cet adherent a deja une reservation active sur ce livre.");
        }

        if (reservationRepository.countByAdherentAndStatutIn(adherent, STATUTS_ACTIFS) >= MAX_RESERVATIONS_ACTIVES) {
            throw new ConflictException(
                    "RG-03 : cet adherent a deja atteint la limite de " + MAX_RESERVATIONS_ACTIVES + " reservations actives.");
        }

        LocalDateTime maintenant = LocalDateTime.now();
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(maintenant.plusDays(DUREE_EXPIRATION_JOURS));
        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> lister(ReservationStatut statut, Integer adherentId) {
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
        return reservations.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ReservationResponse consulter(Integer id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public ReservationResponse annuler(Integer id) {
        Reservation reservation = getOrThrow(id);

        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ConflictException(
                    "RG-05 : seule une reservation EN_ATTENTE ou DISPONIBLE peut etre annulee (statut actuel : "
                            + reservation.getStatut() + ").");
        }

        reservation.setStatut(ReservationStatut.ANNULEE);
        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public void supprimer(Integer id) {
        Reservation reservation = getOrThrow(id);
        reservationRepository.delete(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> listerExpirees() {
        return reservationRepository.findByStatut(ReservationStatut.EXPIREE)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void expirerReservationsDepassees() {
        List<Reservation> reservationsDepassees = reservationRepository
                .findByStatutInAndDateExpirationBefore(STATUTS_ACTIFS, LocalDateTime.now());
        reservationsDepassees.forEach(r -> r.setStatut(ReservationStatut.EXPIREE));
        reservationRepository.saveAll(reservationsDepassees);
    }

    private Reservation getOrThrow(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation avec id " + id + " n'existe pas."));
    }

    private ReservationResponse toResponse(Reservation r) {
        ReservationResponse dto = new ReservationResponse();
        dto.setId(r.getId());
        dto.setLivreId(r.getLivre().getBookId());
        dto.setLivreNom(r.getLivre().getBookName());
        dto.setAdherentId(r.getAdherent().getUserId());
        dto.setAdherentNom(r.getAdherent().getName());
        dto.setDateReservation(r.getDateReservation());
        dto.setDateExpiration(r.getDateExpiration());
        dto.setStatut(r.getStatut());
        return dto;
    }
}
