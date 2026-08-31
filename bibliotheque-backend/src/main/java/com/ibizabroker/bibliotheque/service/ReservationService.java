package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    /** Une réservation est active si son statut est EN_ATTENTE ou DISPONIBLE. */
    private static final List<ReservationStatut> STATUTS_ACTIFS =
            Arrays.asList(ReservationStatut.EN_ATTENTE, ReservationStatut.DISPONIBLE);

    /** RG-03 : nombre maximum de réservations actives simultanées par adhérent. */
    private static final long MAX_RESERVATIONS_ACTIVES = 3;

    /** RG-04 : durée de validité d'une réservation, en jours. */
    private static final int DUREE_VALIDITE_JOURS = 7;

    private final ReservationRepository reservationRepository;

    private final BooksRepository booksRepository;

    private final UsersRepository usersRepository;

    public ReservationService(ReservationRepository reservationRepository,
                              BooksRepository booksRepository,
                              UsersRepository usersRepository) {
        this.reservationRepository = reservationRepository;
        this.booksRepository = booksRepository;
        this.usersRepository = usersRepository;
    }

    /**
     * Créer une réservation.
     * - Validation : livreId et adherentId sont obligatoires (400)
     * - RG-01 : on ne peut réserver qu'un livre indisponible
     * - RG-02 : une seule réservation active par adhérent et par livre
     * - RG-03 : 3 réservations actives simultanées maximum par adhérent
     * - RG-04 : dateExpiration = dateReservation + 7 jours
     */
    @Transactional
    public ReservationResponse createReservation(ReservationRequest request) {
        if (request == null || request.getLivreId() == null) {
            throw new IllegalArgumentException("Le champ livreId est obligatoire.");
        }
        if (request.getAdherentId() == null) {
            throw new IllegalArgumentException("Le champ adherentId est obligatoire.");
        }

        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                        "Livre avec l'id " + request.getLivreId() + " introuvable."));

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                        "Utilisateur avec l'id " + request.getAdherentId() + " introuvable."));

        // Solder les reservations echues de cet adherent avant de juger RG-02 et
        // RG-03. Le balayage periodique ne passe qu'a intervalle regulier : sans
        // ce rattrapage, une reservation expiree depuis quelques minutes
        // continuerait de bloquer une place du quota.
        expirerLesReservationsEchuesDe(adherent.getUserId());

        // RG-01 : on ne peut réserver qu'un livre indisponible.
        if (livre.getNoOfCopies() != null && livre.getNoOfCopies() > 0) {
            throw new BusinessRuleException("RG-01 : le livre \"" + livre.getBookName()
                    + "\" est disponible, il ne peut pas être réservé.");
        }

        // RG-02 : une seule réservation active de cet adhérent sur ce livre.
        boolean dejaReserve = reservationRepository
                .findByAdherentUserId(adherent.getUserId()).stream()
                .anyMatch(r -> STATUTS_ACTIFS.contains(r.getStatut())
                        && r.getLivre().getBookId().equals(livre.getBookId()));
        if (dejaReserve) {
            throw new BusinessRuleException("RG-02 : cet adhérent a déjà une réservation active sur ce livre.");
        }

        // RG-03 : maximum 3 réservations actives simultanées.
        long actives = reservationRepository
                .countByAdherentUserIdAndStatutIn(adherent.getUserId(), STATUTS_ACTIFS);
        if (actives >= MAX_RESERVATIONS_ACTIVES) {
            throw new BusinessRuleException("RG-03 : cet adhérent a déjà "
                    + MAX_RESERVATIONS_ACTIVES + " réservations actives, la limite est atteinte.");
        }

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);

        // Dates déterminées par le serveur, jamais fournies par le client.
        Date maintenant = new Date();
        reservation.setDateReservation(maintenant);

        // RG-04 : dateExpiration = dateReservation + 7 jours.
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(maintenant);
        calendar.add(Calendar.DAY_OF_MONTH, DUREE_VALIDITE_JOURS);
        reservation.setDateExpiration(calendar.getTime());

        reservation.setStatut(ReservationStatut.EN_ATTENTE);

        return toResponse(reservationRepository.save(reservation));
    }

    /**
     * Lister les réservations, filtrables par statut et/ou par adhérent.
     */
    @Transactional(readOnly = true)
    public List<ReservationResponse> listReservations(ReservationStatut statut, Integer adherentId) {
        List<Reservation> reservations;

        if (statut != null && adherentId != null) {
            reservations = reservationRepository.findByAdherentUserIdAndStatut(adherentId, statut);
        } else if (statut != null) {
            reservations = reservationRepository.findByStatut(statut);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Consulter une réservation par son id.
     */
    @Transactional(readOnly = true)
    public ReservationResponse getReservationById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        return toResponse(reservation);
    }

    /**
     * Annuler une réservation.
     * - RG-05 : on ne peut annuler que si le statut est EN_ATTENTE ou DISPONIBLE
     * - RG-06 : une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état
     */
    @Transactional
    public ReservationResponse annulerReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));

        // RG-06 : une réservation terminée ne peut plus changer d'état.
        if (reservation.getStatut() == ReservationStatut.ANNULEE
                || reservation.getStatut() == ReservationStatut.EXPIREE
                || reservation.getStatut() == ReservationStatut.HONOREE) {
            throw new BusinessRuleException("RG-06 : une réservation " + reservation.getStatut()
                    + " ne peut plus changer d'état.");
        }

        // RG-05 : on ne peut annuler qu'une réservation EN_ATTENTE ou DISPONIBLE.
        if (reservation.getStatut() != ReservationStatut.EN_ATTENTE
                && reservation.getStatut() != ReservationStatut.DISPONIBLE) {
            throw new BusinessRuleException("RG-05 : on ne peut annuler qu'une réservation EN_ATTENTE ou DISPONIBLE.");
        }

        reservation.setStatut(ReservationStatut.ANNULEE);
        return toResponse(reservationRepository.save(reservation));
    }

    /**
     * Supprimer une réservation.
     */
    @Transactional
    public void deleteReservation(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));
        reservationRepository.delete(reservation);
    }

    /**
     * RG-04 : passe en EXPIREE toute réservation encore active dont l'échéance
     * est dépassée. Renvoie le nombre de réservations soldées.
     *
     * <p>Sans ce balayage, {@code dateExpiration} n'était qu'une donnée décorative :
     * elle était calculée et stockée, mais jamais relue. Une réservation périmée
     * restait EN_ATTENTE indéfiniment et continuait d'occuper une des trois places
     * du quota RG-03.
     *
     * <p>Appelé périodiquement par {@code ReservationExpirationScheduler}, et à la
     * volée pour l'adhérent concerné au moment de créer une réservation.
     */
    @Transactional
    public int expirerLesReservationsEchues() {
        return expirer(reservationRepository
                .findByStatutInAndDateExpirationBefore(STATUTS_ACTIFS, new Date()));
    }

    /** Variante ciblée sur un adhérent, sans balayer toute la table. */
    private void expirerLesReservationsEchuesDe(Integer adherentId) {
        expirer(reservationRepository.findByAdherentUserIdAndStatutInAndDateExpirationBefore(
                adherentId, STATUTS_ACTIFS, new Date()));
    }

    private int expirer(List<Reservation> echues) {
        for (Reservation echue : echues) {
            echue.setStatut(ReservationStatut.EXPIREE);
        }
        reservationRepository.saveAll(echues);
        return echues.size();
    }

    /**
     * Signale qu'un exemplaire de ce livre vient d'être rendu, et propose le
     * livre au premier réservataire de la file : sa réservation passe de
     * EN_ATTENTE à DISPONIBLE.
     *
     * <p>Le statut DISPONIBLE existait dans l'énumération et comptait déjà comme
     * actif dans {@link #STATUTS_ACTIFS}, mais aucun code ne l'écrivait jamais :
     * la branche correspondante de RG-05 était inatteignable.
     *
     * <p>L'échéance n'est pas repoussée : RG-04 fixe la validité à sept jours à
     * compter de la réservation, pas de la mise à disposition. Les réservations
     * déjà périmées sont soldées d'abord, pour ne pas proposer le livre à
     * quelqu'un dont la réservation ne vaut plus.
     *
     * @return la réservation servie, ou {@link Optional#empty()} si personne
     *         n'attend ce livre.
     */
    @Transactional
    public Optional<ReservationResponse> signalerRetour(Integer livreId) {
        if (livreId == null) {
            return Optional.empty();
        }

        expirerLesReservationsEchues();

        return reservationRepository
                .findByLivreBookIdAndStatutOrderByDateReservationAsc(
                        livreId, ReservationStatut.EN_ATTENTE)
                .stream()
                .findFirst()
                .map(premiere -> {
                    premiere.setStatut(ReservationStatut.DISPONIBLE);
                    return toResponse(reservationRepository.save(premiere));
                });
    }

    /**
     * RG-07 : nombre d'exemplaires de ce livre deja promis a quelqu'un d'autre
     * que {@code adherentId}.
     *
     * <p>Une reservation DISPONIBLE dit qu'un exemplaire attend son reservataire.
     * Sans ce decompte, le premier venu emprunte l'exemplaire rendu et le
     * reservataire, prevenu que son livre est disponible, le trouve deja parti :
     * la file d'attente n'apporte alors strictement rien.
     *
     * <p>Le calcul exclut les reservations de l'interesse lui-meme, dont c'est
     * precisement le tour.
     */
    @Transactional(readOnly = true)
    public long compterExemplairesPromisAAutrui(Integer livreId, Integer adherentId) {
        if (livreId == null) {
            return 0;
        }

        return reservationRepository
                .findByLivreBookIdAndStatut(livreId, ReservationStatut.DISPONIBLE).stream()
                .filter(reservation -> adherentId == null
                        || !adherentId.equals(reservation.getAdherent().getUserId()))
                .count();
    }

    /**
     * Solde la reservation qu'un emprunt vient de satisfaire : elle passe en
     * HONOREE.
     *
     * <p>Ce statut existait dans l'enumeration et etait propose par les filtres
     * de l'API, mais aucun code ne l'ecrivait : une reservation servie restait
     * active indefiniment et continuait d'occuper une des trois places du quota
     * RG-03, alors meme que l'adherent tenait le livre entre les mains.
     *
     * @return la reservation honoree, ou {@link Optional#empty()} si l'adherent
     *         n'en avait aucune sur ce livre.
     */
    @Transactional
    public Optional<ReservationResponse> honorerLaReservation(Integer livreId, Integer adherentId) {
        if (livreId == null || adherentId == null) {
            return Optional.empty();
        }

        return reservationRepository
                .findByAdherentUserIdAndLivreBookIdAndStatutIn(adherentId, livreId, STATUTS_ACTIFS)
                .stream()
                .findFirst()
                .map(reservation -> {
                    reservation.setStatut(ReservationStatut.HONOREE);
                    return toResponse(reservationRepository.save(reservation));
                });
    }

    /**
     * Convertit une entité Reservation en ReservationResponse (DTO de sortie).
     */
    private ReservationResponse toResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setReservationId(reservation.getReservationId());
        response.setLivreId(reservation.getLivre().getBookId());
        response.setLivreNom(reservation.getLivre().getBookName());
        response.setAdherentId(reservation.getAdherent().getUserId());
        response.setAdherentNom(reservation.getAdherent().getName());
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());
        return response;
    }
}
