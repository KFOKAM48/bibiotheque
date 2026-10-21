package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    /**
     * RG-02 : Check if an active reservation already exists for a given user and book.
     */
    Optional<Reservation> findByAdherentAndLivreAndStatutIn(
            Users adherent, Books livre, List<StatutReservation> statuts);

    /**
     * RG-03 : Count active reservations for a given user.
     */
    long countByAdherentAndStatutIn(Users adherent, List<StatutReservation> statuts);

    /**
     * GET filtered: find reservations by status.
     */
    List<Reservation> findByStatut(StatutReservation statut);

    /**
     * GET filtered: find reservations by user.
     */
    List<Reservation> findByAdherent(Users adherent);

    /**
     * GET filtered: find reservations by user and status.
     */
    List<Reservation> findByAdherentAndStatut(Users adherent, StatutReservation statut);
}
