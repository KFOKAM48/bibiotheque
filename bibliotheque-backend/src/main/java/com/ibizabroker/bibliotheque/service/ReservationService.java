package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationService {
    private static final Set<ReservationEnum> STATUTS_ACTIFS =
            EnumSet.of(ReservationEnum.EN_ATTENTE, ReservationEnum.DISPONIBLE);
    private static final int MAX_RESERVATIONS_ACTIVES = 3;
    private static final int DUREE_VALIDITE_JOURS = 7;
    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private BooksRepository booksRepository;
    @Autowired
    private UsersRepository usersRepository;


    @Transactional
    public ReservationResponse creerReservation(ReservationRequest dto) {

        Books livre = booksRepository.findById(dto.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec id " + dto.getLivreId() + " introuvable."));

        Users adherent = usersRepository.findById(dto.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Adherent avec id " + dto.getAdherentId() + " introuvable."));

        // RG-01 : on ne peut reserver qu'un livre indisponible.
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 violee : le livre \"" + livre.getBookName() + "\" est disponible (" +
                            livre.getNoOfCopies() + " copie(s) restante(s)) ; " +
                            "la reservation n'est autorisee que pour un livre indisponible.");
        }

        // RG-02 : un adherent ne peut avoir qu'une seule reservation active sur un meme livre.
        List<Reservation> reservationsExistantes = reservationRepository
                .findByAdherent_UserIdAndLivre_BookIdAndStatutIn(
                        dto.getAdherentId(), dto.getLivreId(), STATUTS_ACTIFS);
        if (!reservationsExistantes.isEmpty()) {
            throw new ConflictException(
                    "RG-02 violee : l'adherent " + dto.getAdherentId() +
                            " a deja une reservation active sur le livre " + dto.getLivreId() + ".");
        }

        // RG-03 : un adherent ne peut pas depasser 3 reservations actives simultanees.
        long nbReservationsActives = reservationRepository
                .countByAdherent_UserIdAndStatutIn(dto.getAdherentId(), STATUTS_ACTIFS);
        if (nbReservationsActives >= MAX_RESERVATIONS_ACTIVES) {
            throw new ConflictException(
                    "RG-03 violee : l'adherent " + dto.getAdherentId() +
                            " a deja " + nbReservationsActives +
                            " reservations actives (maximum autorise : " + MAX_RESERVATIONS_ACTIVES + ").");
        }

        // RG-04 : dateExpiration = dateReservation + 7 jours, calculee cote serveur.
        Date dateReservation = new Date();
        Date dateExpiration = ajouterJours(dateReservation, DUREE_VALIDITE_JOURS);

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(dateReservation);
        reservation.setDateExpiration(dateExpiration);
        reservation.setStatut(ReservationEnum.EN_ATTENTE);

        Reservation sauvegardee = reservationRepository.save(reservation);
        return toDto(sauvegardee);
    }


    public List<ReservationResponse> listerReservations(ReservationEnum statut, Integer adherentId) {
        return reservationRepository.search(statut, adherentId)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public ReservationResponse consulterReservation(Long id) {
        return toDto(getReservationOu404(id));
    }

    @Transactional
    public ReservationResponse annulerReservation(Long id) {
        Reservation reservation = getReservationOu404(id);

        // RG-05 / RG-06 : seule une reservation EN_ATTENTE ou DISPONIBLE peut etre annulee ;
        // une reservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'etat.
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ConflictException(
                    "RG-05 violee : impossible d'annuler la reservation " + id +
                            ", son statut actuel est " + reservation.getStatut() +
                            " (seuls EN_ATTENTE et DISPONIBLE sont annulables).");
        }

        reservation.setStatut(ReservationEnum.ANNULEE);
        Reservation sauvegardee = reservationRepository.save(reservation);
        return toDto(sauvegardee);
    }


    @Transactional
    public void supprimerReservation(Long id) {
        Reservation reservation = getReservationOu404(id);
        reservationRepository.delete(reservation);
    }

    public List<ReservationResponse> listerReservationsExpirees() {
        return reservationRepository.findByStatut(ReservationEnum.EXPIREE)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }


    @Transactional
    public void expirerReservationsPerimees() {
        List<Reservation> perimees = reservationRepository
                .findByStatutInAndDateExpirationBefore(STATUTS_ACTIFS, new Date());
        for (Reservation r : perimees) {
            r.setStatut(ReservationEnum.EXPIREE);
        }
        reservationRepository.saveAll(perimees);
    }



    private Reservation getReservationOu404(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation avec id " + id + " introuvable."));
    }

    private Date ajouterJours(Date date, int jours) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.DATE, jours);
        return calendar.getTime();
    }

    private ReservationResponse toDto(Reservation r) {
        return ReservationResponse.builder()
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
