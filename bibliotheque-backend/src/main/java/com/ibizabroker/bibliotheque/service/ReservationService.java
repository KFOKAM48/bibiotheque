package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.CompteurReservationsDto;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDto;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.AccesRefuseException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.RegleGestionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    /**
     * RG-03 : un adhérent ne peut pas dépasser 3 réservations actives simultanées.
     */
    private static final long MAX_RESERVATIONS_ACTIVES = 3;

    /**
     * RG-04 : dateExpiration = dateReservation + 7 jours.
     */
    private static final long DUREE_VALIDITE_EN_JOURS = 7;

    /**
     * Seul un administrateur voit et manipule les réservations de tous les adhérents.
     */
    private static final String ROLE_ADMIN = "ROLE_Admin";

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    public ReservationResponseDto createReservation(ReservationRequestDto reservationDetails) {
        verifierAccesAdherent(reservationDetails.getAdherentId());

        Books livre = booksRepository.findById(reservationDetails.getLivreId())
                .orElseThrow(() -> new NotFoundException("Le livre d'identifiant " + reservationDetails.getLivreId() + " n'existe pas."));
        Users adherent = usersRepository.findById(reservationDetails.getAdherentId())
                .orElseThrow(() -> new NotFoundException("L'adhérent d'identifiant " + reservationDetails.getAdherentId() + " n'existe pas."));

        // RG-01 : on ne peut réserver qu'un livre indisponible.
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() >= 1) {
            throw new RegleGestionException("RG-01 : le livre \"" + livre.getBookName()
                    + "\" est disponible, il doit être emprunté et non réservé.");
        }

        // RG-02 : une seule réservation active par adhérent et par livre.
        if (reservationRepository.existsByAdherentUserIdAndLivreBookIdAndStatutIn(
                adherent.getUserId(), livre.getBookId(), StatutReservation.ACTIFS)) {
            throw new RegleGestionException("RG-02 : " + adherent.getName()
                    + " a déjà une réservation active sur le livre \"" + livre.getBookName() + "\".");
        }

        // RG-03 : 3 réservations actives au maximum.
        long reservationsActives = reservationRepository.countByAdherentUserIdAndStatutIn(
                adherent.getUserId(), StatutReservation.ACTIFS);
        if (reservationsActives >= MAX_RESERVATIONS_ACTIVES) {
            throw new RegleGestionException("RG-03 : " + adherent.getName() + " a déjà "
                    + MAX_RESERVATIONS_ACTIVES + " réservations actives, la limite est atteinte.");
        }

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);

        // dateReservation est générée par le serveur, jamais fournie par le client.
        LocalDateTime dateReservation = LocalDateTime.now();
        reservation.setDateReservation(dateReservation);
        // RG-04 : dateExpiration calculée côté serveur.
        reservation.setDateExpiration(dateReservation.plusDays(DUREE_VALIDITE_EN_JOURS));
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        return toResponseDto(reservationRepository.save(reservation));
    }

    public List<ReservationResponseDto> getAllReservations(StatutReservation statut, Integer adherentId) {
        // Un adhérent ne voit que ses propres réservations, quel que soit le filtre demandé.
        Integer adherentFiltre = estAdmin() ? adherentId : getUtilisateurConnecte().getUserId();

        List<Reservation> reservations;
        if (statut != null && adherentFiltre != null) {
            reservations = reservationRepository.findByAdherentUserIdAndStatut(adherentFiltre, statut);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentFiltre != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentFiltre);
        } else {
            reservations = reservationRepository.findAll();
        }
        return toResponseDtoList(reservations);
    }

    public ReservationResponseDto getReservationById(Integer id) {
        Reservation reservation = findReservation(id);
        verifierAccesAdherent(reservation.getAdherent().getUserId());
        return toResponseDto(reservation);
    }

    public ReservationResponseDto cancelReservation(Integer id) {
        Reservation reservation = findReservation(id);
        verifierAccesAdherent(reservation.getAdherent().getUserId());

        // RG-06 : une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état.
        if (reservation.getStatut().estTerminal()) {
            throw new RegleGestionException("RG-06 : la réservation " + id + " est " + reservation.getStatut()
                    + ", elle ne peut plus changer d'état.");
        }
        // RG-05 : annulation possible seulement depuis EN_ATTENTE ou DISPONIBLE.
        if (!reservation.getStatut().estActif()) {
            throw new RegleGestionException("RG-05 : la réservation " + id + " est " + reservation.getStatut()
                    + ", seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        return toResponseDto(reservationRepository.save(reservation));
    }

    public void deleteReservation(Integer id) {
        reservationRepository.delete(findReservation(id));
    }

    /**
     * Un compteur par adhérent : l'administrateur les obtient tous, un adhérent le sien.
     */
    public List<CompteurReservationsDto> getCompteursReservationsActives() {
        if (!estAdmin()) {
            Users utilisateurConnecte = getUtilisateurConnecte();
            return Collections.singletonList(toCompteurDto(utilisateurConnecte,
                    reservationRepository.countByAdherentUserIdAndStatutIn(
                            utilisateurConnecte.getUserId(), StatutReservation.ACTIFS)));
        }

        Map<Integer, Long> activesParAdherent = reservationRepository.findByStatutIn(StatutReservation.ACTIFS)
                .stream()
                .collect(Collectors.groupingBy(reservation -> reservation.getAdherent().getUserId(),
                        Collectors.counting()));

        return usersRepository.findAll().stream()
                .map(adherent -> toCompteurDto(adherent,
                        activesParAdherent.getOrDefault(adherent.getUserId(), 0L)))
                .collect(Collectors.toList());
    }

    public List<ReservationResponseDto> getExpiredReservations() {
        if (estAdmin()) {
            return toResponseDtoList(reservationRepository.findByStatut(StatutReservation.EXPIREE));
        }
        return toResponseDtoList(reservationRepository.findByAdherentUserIdAndStatut(
                getUtilisateurConnecte().getUserId(), StatutReservation.EXPIREE));
    }

    /**
     * RG-07 : le retour d'un exemplaire rend disponibles les réservations en attente de ce livre.
     * Leur date d'expiration est recalculée à partir du retour, pour laisser à chaque adhérent
     * un délai complet pour venir chercher le livre.
     *
     * @return le nombre de réservations passées au statut DISPONIBLE.
     */
    public int signalerRetourLivre(Integer livreId) {
        List<Reservation> enAttente = reservationRepository.findByLivreBookIdAndStatut(
                livreId, StatutReservation.EN_ATTENTE);

        LocalDateTime dateRetour = LocalDateTime.now();
        enAttente.forEach(reservation -> {
            reservation.setStatut(StatutReservation.DISPONIBLE);
            reservation.setDateExpiration(dateRetour.plusDays(DUREE_VALIDITE_EN_JOURS));
        });
        reservationRepository.saveAll(enAttente);
        return enAttente.size();
    }

    /**
     * Fait passer en EXPIREE les réservations actives dont la date d'expiration est dépassée.
     *
     * @return le nombre de réservations expirées.
     */
    public int expireOutdatedReservations() {
        List<Reservation> depassees = reservationRepository.findByStatutInAndDateExpirationBefore(
                StatutReservation.ACTIFS, LocalDateTime.now());
        depassees.forEach(reservation -> reservation.setStatut(StatutReservation.EXPIREE));
        reservationRepository.saveAll(depassees);
        return depassees.size();
    }

    /**
     * Cloisonnement : hors administrateur, un adhérent n'agit que sur ses propres réservations.
     */
    private void verifierAccesAdherent(Integer adherentId) {
        if (estAdmin()) {
            return;
        }
        Users utilisateurConnecte = getUtilisateurConnecte();
        if (!utilisateurConnecte.getUserId().equals(adherentId)) {
            throw new AccesRefuseException("Un adhérent ne peut consulter et gérer que ses propres réservations.");
        }
    }

    private boolean estAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ROLE_ADMIN::equals);
    }

    private Users getUtilisateurConnecte() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new AccesRefuseException("Aucun utilisateur authentifié pour cette requête.");
        }
        return usersRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new NotFoundException("L'utilisateur " + authentication.getName() + " n'existe pas."));
    }

    private Reservation findReservation(Integer id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("La réservation d'identifiant " + id + " n'existe pas."));
    }

    private List<ReservationResponseDto> toResponseDtoList(List<Reservation> reservations) {
        return reservations.stream().map(this::toResponseDto).collect(Collectors.toList());
    }

    private CompteurReservationsDto toCompteurDto(Users adherent, long reservationsActives) {
        CompteurReservationsDto dto = new CompteurReservationsDto();
        dto.setAdherentId(adherent.getUserId());
        dto.setAdherentNom(adherent.getName());
        dto.setReservationsActives(reservationsActives);
        dto.setQuota(MAX_RESERVATIONS_ACTIVES);
        return dto;
    }

    private ReservationResponseDto toResponseDto(Reservation reservation) {
        ReservationResponseDto dto = new ReservationResponseDto();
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
