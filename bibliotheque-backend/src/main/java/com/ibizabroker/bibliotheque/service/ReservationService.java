package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service contenant toute la logique métier pour les réservations.
 * 
 * Ce service est le SEUL endroit où la logique métier est implémentée.
 * Le contrôleur ne fait que déléguer au service.
 * 
 * Règles de gestion implémentées :
 * - RG-01 : On ne peut réserver qu'un livre indisponible
 * - RG-02 : Un adhérent ne peut avoir qu'une seule réservation active par livre
 * - RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
 * - RG-04 : dateExpiration = dateReservation + 7 jours
 * - RG-05 : Annulation possible uniquement si statut = EN_ATTENTE ou DISPONIBLE
 * - RG-06 : Statuts terminaux ne changent plus
 */
@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    /**
     * Statuts considérés comme "actifs" pour une réservation.
     * Une réservation est dite "active" si son statut est EN_ATTENTE ou DISPONIBLE.
     */
    private static final List<StatutReservation> STATUTS_ACTIFS = Arrays.asList(
            StatutReservation.EN_ATTENTE,
            StatutReservation.DISPONIBLE
    );

    /**
     * Statuts "terminaux" qui ne peuvent plus changer (RG-06).
     */
    private static final List<StatutReservation> STATUTS_TERMINAUX = Arrays.asList(
            StatutReservation.ANNULEE,
            StatutReservation.EXPIREE,
            StatutReservation.HONOREE
    );

    /**
     * Crée une nouvelle réservation.
     * 
     * Logique métier implémentée :
     * - Vérifie que le livre existe (404)
     * - Vérifie que l'adhérent existe (404)
     * - RG-01 : Vérifie que le livre est indisponible (409)
     * - RG-02 : Vérifie qu'aucune réservation active n'existe pour ce livre (409)
     * - RG-03 : Vérifie que l'adhérent n'a pas atteint la limite de 3 (409)
     * - RG-04 : Calcule la date d'expiration (dateReservation + 7 jours)
     * 
     * @param inputDTO le DTO contenant livreId et adherentId
     * @return le DTO de sortie avec toutes les informations de la réservation
     * @throws NotFoundException si le livre ou l'adhérent n'existe pas
     * @throws ConflictException si une règle de gestion est violée
     */
    public ReservationOutputDTO create(ReservationInputDTO inputDTO) {
        // 1. Vérifier que le livre existe
        Books livre = booksRepository.findById(inputDTO.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + inputDTO.getLivreId() + " n'existe pas"));

        // 2. Vérifier que l'adhérent existe
        Users adherent = usersRepository.findById(inputDTO.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Adhérent avec l'id " + inputDTO.getAdherentId() + " n'existe pas"));

        // 3. RG-01 : On ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                    "Règle RG-01 : On ne peut réserver qu'un livre indisponible. " +
                    "Le livre '" + livre.getBookName() + "' est encore disponible (" +
                    livre.getNoOfCopies() + " exemplaire(s)).");
        }

        // 4. RG-02 : Un adhérent ne peut avoir qu'une seule réservation active par livre
        Optional<Reservation> existingReservation = reservationRepository
                .findByLivreBookIdAndAdherentUserIdAndStatutIn(
                        inputDTO.getLivreId(),
                        inputDTO.getAdherentId(),
                        STATUTS_ACTIFS);

        if (existingReservation.isPresent()) {
            throw new ConflictException(
                    "Règle RG-02 : Un adhérent ne peut avoir qu'une seule réservation active par livre. " +
                    "Vous avez déjà une réservation active pour ce livre (statut : " +
                    existingReservation.get().getStatut() + ").");
        }

        // 5. RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long activeReservations = reservationRepository.countByAdherentUserIdAndStatutIn(
                inputDTO.getAdherentId(),
                STATUTS_ACTIFS);

        if (activeReservations >= 3) {
            throw new ConflictException(
                    "Règle RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées. " +
                    "Vous avez actuellement " + activeReservations + " réservation(s) active(s).");
        }

        // 6. Créer la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        // 7. RG-04 : dateExpiration = dateReservation + 7 jours (côté serveur)
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        calendar.add(Calendar.DATE, 7);

        reservation.setDateReservation(now);
        reservation.setDateExpiration(calendar.getTime());

        // 8. Sauvegarder
        Reservation savedReservation = reservationRepository.save(reservation);

        // 9. Convertir en DTO de sortie
        return convertToOutputDTO(savedReservation);
    }

    /**
     * Liste les réservations avec filtrage optionnel.
     * 
     * @param statut filtre par statut (optionnel)
     * @param adherentId filtre par adhérent (optionnel)
     * @return la liste des réservations correspondantes
     */
    public List<ReservationOutputDTO> list(String statut, Integer adherentId) {
        List<Reservation> reservations;

        if (statut != null && adherentId != null) {
            // Filtrer par statut ET adhérent
            StatutReservation statutEnum = StatutReservation.valueOf(statut);
            reservations = reservationRepository.findByStatutAndAdherentUserId(statutEnum, adherentId);
        } else if (statut != null) {
            // Filtrer par statut uniquement
            StatutReservation statutEnum = StatutReservation.valueOf(statut);
            reservations = reservationRepository.findByStatut(statutEnum);
        } else if (adherentId != null) {
            // Filtrer par adhérent uniquement
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else {
            // Pas de filtre, retourner toutes les réservations
            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::convertToOutputDTO)
                .collect(Collectors.toList());
    }

    /**
     * Consulte une réservation par son ID.
     * 
     * @param id l'identifiant de la réservation
     * @return le DTO de sortie avec toutes les informations
     * @throws NotFoundException si la réservation n'existe pas
     */
    public ReservationOutputDTO getById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " n'existe pas"));

        return convertToOutputDTO(reservation);
    }

    /**
     * Annule une réservation (soft delete).
     * 
     * RG-05 : Annulation possible uniquement si statut = EN_ATTENTE ou DISPONIBLE.
     * RG-06 : Statuts terminaux ne changent plus.
     * 
     * @param id l'identifiant de la réservation à annuler
     * @return le DTO de sortie mis à jour
     * @throws NotFoundException si la réservation n'existe pas
     * @throws ConflictException si le statut ne permet pas l'annulation (RG-05, RG-06)
     */
    public ReservationOutputDTO annuler(Integer id) {
        // 1. Vérifier que la réservation existe
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " n'existe pas"));

        // 2. RG-06 : Vérifier que le statut n'est pas terminal
        if (STATUTS_TERMINAUX.contains(reservation.getStatut())) {
            throw new ConflictException(
                    "Règle RG-06 : Le statut '" + reservation.getStatut() +
                    "' est un statut terminal et ne peut plus changer.");
        }

        // 3. RG-05 : Vérifier que le statut permet l'annulation
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ConflictException(
                    "Règle RG-05 : Une réservation ne peut être annulée que si son statut est " +
                    "EN_ATTENTE ou DISPONIBLE. Statut actuel : " + reservation.getStatut());
        }

        // 4. Annuler la réservation
        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation updatedReservation = reservationRepository.save(reservation);

        // 5. Convertir en DTO de sortie
        return convertToOutputDTO(updatedReservation);
    }

    /**
     * Supprime définitivement une réservation (hard delete).
     * 
     * @param id l'identifiant de la réservation à supprimer
     * @throws NotFoundException si la réservation n'existe pas
     */
    public void delete(Integer id) {
        // 1. Vérifier que la réservation existe
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Réservation avec l'id " + id + " n'existe pas"));

        // 2. Supprimer
        reservationRepository.delete(reservation);
    }

    /**
     * Convertit une entité Reservation en DTO de sortie.
     * 
     * Cette méthode assure que l'entité ne sort JAMAIS directement du service.
     * Seul le DTO est envoyé au contrôleur et donc au client.
     * 
     * @param reservation l'entité à convertir
     * @return le DTO de sortie
     */
    private ReservationOutputDTO convertToOutputDTO(Reservation reservation) {
        ReservationOutputDTO dto = new ReservationOutputDTO();

        dto.setReservationId(reservation.getReservationId());
        dto.setDateReservation(reservation.getDateReservation());
        dto.setDateExpiration(reservation.getDateExpiration());
        dto.setStatut(reservation.getStatut());

        // Extraire les informations du livre
        if (reservation.getLivre() != null) {
            dto.setLivreId(reservation.getLivre().getBookId());
            dto.setLivreNom(reservation.getLivre().getBookName());
        }

        // Extraire les informations de l'adhérent
        if (reservation.getAdherent() != null) {
            dto.setAdherentId(reservation.getAdherent().getUserId());
            dto.setAdherentNom(reservation.getAdherent().getName());
        }

        return dto;
    }
}
