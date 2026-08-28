package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    List<Reservation> findByAdherentUserId(Integer adherentId);
    List<Reservation> findByStatut(StatutReservation statut);
    List<Reservation> findByAdherentUserIdAndStatut(Integer adherentId, StatutReservation statut);
    List<Reservation> findByAdherentUserIdAndLivreBookIdAndStatutIn(
            Integer adherentId,
            Integer livreId,
            List<StatutReservation> statuts
    );
    long countByAdherentUserIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);
}
