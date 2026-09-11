package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByAdherentIdAndLivreIdAndStatutIn(Integer adherentId, Integer livreId, List<StatutReservation> statuts);

    List<Reservation> findByAdherentIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);
    List<Reservation> findByAdherentId(Integer adherentId);
}