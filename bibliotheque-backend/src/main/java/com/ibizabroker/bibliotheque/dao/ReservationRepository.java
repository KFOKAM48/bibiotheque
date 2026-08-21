package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    List<Reservation> findByAdherentIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);
    List<Reservation> findByStatut(StatutReservation statut);
    boolean existsByAdherentIdAndLivreIdAndStatutIn(Integer adherentId, Integer livreId, List<StatutReservation> statuts);
    int countByAdherentIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);
}
