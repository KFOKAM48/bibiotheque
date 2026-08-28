package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    // GET /api/reservations?statut=...
    List<Reservation> findByStatut(StatutReservation statut);

    // GET /api/reservations?adherentId=...
    List<Reservation> findByAdherent_UserId(Integer adherentId);

    // GET /api/reservations?statut=...&adherentId=...
    List<Reservation> findByAdherent_UserIdAndStatut(Integer adherentId, StatutReservation statut);

    // RG-02 : une seule réservation active par adhérent sur un même livre
    List<Reservation> findByLivre_BookIdAndAdherent_UserIdAndStatutIn(
            Integer livreId, Integer adherentId, List<StatutReservation> statuts);

    // RG-03 : maximum 3 réservations actives simultanées par adhérent
    long countByAdherent_UserIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);
}
