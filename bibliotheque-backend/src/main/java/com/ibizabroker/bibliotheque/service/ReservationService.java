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

    private static final List<StatutReservation> STATUTS_ACTIFS = Arrays.asList(StatutReservation.EN_ATTENTE,
            StatutReservation.DISPONIBLE);

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    // ---- CREATE ----
    public ReservationResponseDTO creerReservation(ReservationRequestDTO requestDTO) {

        if (requestDTO.getLivreId() == null) {
            throw new IllegalArgumentException("livreId est obligatoire");
        }
        if (requestDTO.getAdherentId() == null) {
            throw new IllegalArgumentException("adherentId est obligatoire");
        }

        Books livre = booksRepository.findById(requestDTO.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre introuvable avec id " + requestDTO.getLivreId()));

        Users adherent = usersRepository.findById(requestDTO.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent introuvable avec id " + requestDTO.getAdherentId()));

        // RG-01 : on ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "RG-01 violée : le livre \"" + livre.getBookName() + "\" est disponible, réservation impossible");
        }

        // RG-02 : une seule réservation active par (adhérent, livre)
        List<Reservation> existantes = reservationRepository
                .findByAdherentAndLivreAndStatutIn(adherent, livre, STATUTS_ACTIFS);
        if (!existantes.isEmpty()) {
            throw new ConflictException("RG-02 violée : cet adhérent a déjà une réservation active sur ce livre");
        }

        // RG-03 : maximum 3 réservations actives simultanées par adhérent
        long nbActives = reservationRepository.countByAdherentAndStatutIn(adherent, STATUTS_ACTIFS);
        if (nbActives >= 3) {
            throw new ConflictException("RG-03 violée : l'adhérent a déjà 3 réservations actives");
        }

        // RG-04 : dateExpiration = dateReservation + 7 jours, calculée côté serveur
        Date maintenant = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(maintenant);
        calendar.add(Calendar.DATE, 7);
        Date expiration = calendar.getTime();

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(maintenant);
        reservation.setDateExpiration(expiration);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        Reservation sauvegardee = reservationRepository.save(reservation);
        return toResponseDTO(sauvegardee);
    }

    // ---- READ (liste, filtrable) ----
    public List<ReservationResponseDTO> listerReservations(StatutReservation statut, Integer adherentId) {
        List<Reservation> toutes = reservationRepository.findAll();

        return toutes.stream()
                .filter(r -> statut == null || r.getStatut() == statut)
                .filter(r -> adherentId == null || r.getAdherent().getUserId().equals(adherentId))
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    // ---- READ (par id) ----
    public ReservationResponseDTO consulterReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation introuvable avec id " + id));
        return toResponseDTO(reservation);
    }

    // ---- ANNULER ----
    public ReservationResponseDTO annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation introuvable avec id " + id));

        // RG-05 : annulation possible seulement si EN_ATTENTE ou DISPONIBLE
        // RG-06 : un statut terminal (ANNULEE/EXPIREE/HONOREE) ne change plus jamais
        // d'état
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ConflictException(
                    "RG-05 violée : impossible d'annuler une réservation au statut " + reservation.getStatut());
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation sauvegardee = reservationRepository.save(reservation);
        return toResponseDTO(sauvegardee);
    }

    // ---- DELETE ----
    public void supprimerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation introuvable avec id " + id));
        reservationRepository.delete(reservation);
    }

    // ---- Conversion entité -> DTO (jamais l'entité ne sort du service) ----
    private ReservationResponseDTO toResponseDTO(Reservation reservation) {
        ReservationResponseDTO dto = new ReservationResponseDTO();
        dto.setId(reservation.getReservationId());
        dto.setLivreId(reservation.getLivre().getBookId());
        dto.setLivreNom(reservation.getLivre().getBookName());
        dto.setAdherentId(reservation.getAdherent().getUserId());
        dto.setAdherentNom(reservation.getAdherent().getName());
        dto.setDateReservation(reservation.getDateReservation());
        dto.setDateExpiration(reservation.getDateExpiration());
        dto.setStatut(reservation.getStatut());
        return dto;
    }

}
