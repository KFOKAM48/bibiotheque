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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
        if (dto.getLivreId() == null) {
            throw new BadRequestException("livreId est obligatoire");
        }

        Users appelant = utilisateurCourant();
        Integer adherentId;

        if (estBibliothecaire(appelant)) {
            if (dto.getAdherentId() == null) {
                throw new BadRequestException("adherentId est obligatoire");
            }
            adherentId = dto.getAdherentId();
        } else {
            // RS-04 : l'identité vient du token, jamais du corps de la requête
            adherentId = appelant.getUserId();
        }

        Books livre = booksRepository.findById(dto.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec id " + dto.getLivreId() + " introuvable"));

        Users adherent = usersRepository.findById(adherentId)
                .orElseThrow(() -> new NotFoundException("Adhérent avec id " + adherentId + " introuvable"));

        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01: le livre est disponible, la réservation est refusée");
        }

        List<Reservation> existantes = reservationRepository
                .findByAdherent_UserIdAndLivre_BookIdAndStatutIn(adherentId, dto.getLivreId(), STATUTS_ACTIFS);
        if (!existantes.isEmpty()) {
            throw new ConflictException("RG-02: l'adhérent a déjà une réservation active sur ce livre");
        }

        List<Reservation> actives = reservationRepository
                .findByAdherent_UserIdAndStatutIn(adherentId, STATUTS_ACTIFS);
        if (actives.size() >= LIMITE_RESERVATIONS_ACTIVES) {
            throw new ConflictException("RG-03: l'adhérent a atteint la limite de " + LIMITE_RESERVATIONS_ACTIVES + " réservations actives");
        }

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

    public List<ReservationDTO> lister(StatutReservation statut, Integer adherentIdParam) {
        Users appelant = utilisateurCourant();

        // RS-05 : un ADHERENT ne voit que ses propres réservations, quel que soit le paramètre envoyé
        Integer adherentId = estBibliothecaire(appelant) ? adherentIdParam : appelant.getUserId();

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
        verifierProprietaireOuBibliothecaire(reservation);
        return versDTO(reservation);
    }

    public ReservationDTO annuler(Integer id) {
        Reservation reservation = trouverOuLever(id);
        verifierProprietaireOuBibliothecaire(reservation);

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

    private Users utilisateurCourant() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return usersRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Utilisateur authentifié introuvable"));
    }

    private boolean estBibliothecaire(Users user) {
        return user.getRole().stream().anyMatch(r -> "Admin".equals(r.getRoleName()));
    }

    private void verifierProprietaireOuBibliothecaire(Reservation reservation) {
        Users appelant = utilisateurCourant();
        if (!estBibliothecaire(appelant) && !reservation.getAdherent().getUserId().equals(appelant.getUserId())) {
            throw new AccessDeniedException("RS-03: vous n'avez pas accès à cette réservation");
        }
    }
}