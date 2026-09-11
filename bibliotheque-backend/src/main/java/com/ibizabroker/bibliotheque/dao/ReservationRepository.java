package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatut(ReservationStatut statut);

    List<Reservation> findByAdherentUserId(Integer userId);

    List<Reservation> findByAdherentUserIdAndStatut(Integer userId, ReservationStatut statut);

    List<Reservation> findByLivreBookId(Integer bookId);

    long countByAdherentUserIdAndStatutIn(Integer userId, List<ReservationStatut> statuts);

    /** Reservations encore actives dont l'echeance est depassee (RG-04). */
    List<Reservation> findByStatutInAndDateExpirationBefore(List<ReservationStatut> statuts, Date instant);

    /** Idem, restreint a un adherent : sert a solder son quota avant de le juger. */
    List<Reservation> findByAdherentUserIdAndStatutInAndDateExpirationBefore(
            Integer userId, List<ReservationStatut> statuts, Date instant);

    /**
     * File d'attente d'un livre, du plus ancien reservataire au plus recent.
     * C'est l'ordre dans lequel un exemplaire rendu est propose.
     */
    List<Reservation> findByLivreBookIdAndStatutOrderByDateReservationAsc(
            Integer bookId, ReservationStatut statut);

    /**
     * Reservations d'un livre portant un statut donne. Interrogee avec
     * DISPONIBLE, elle nomme les exemplaires deja mis de cote (RG-07).
     */
    List<Reservation> findByLivreBookIdAndStatut(Integer bookId, ReservationStatut statut);

    /**
     * Reservations d'un adherent sur un livre donne, restreintes a certains
     * statuts : sert a retrouver celle qu'un emprunt vient de satisfaire.
     */
    List<Reservation> findByAdherentUserIdAndLivreBookIdAndStatutIn(
            Integer userId, Integer bookId, List<ReservationStatut> statuts);
}