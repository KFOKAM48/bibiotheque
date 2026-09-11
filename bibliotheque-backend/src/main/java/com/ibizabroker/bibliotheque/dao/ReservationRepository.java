package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.enums.StatusReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    List<Reservation> findByStatut(StatusReservation statut);
    List<Reservation> findByAdherentId(Integer adherentId);
    List<Reservation> findByAdherentIdAndStatut(Integer adherentId, StatusReservation statut);
    List<Reservation> findByAdherentIdAndStatutIn(Integer adherentId, List<StatusReservation> statuts);
    List<Reservation> findByAdherentIdAndLivreIdAndStatutIn(Integer adherentId, Integer livreId, List<StatusReservation> statuts);
    List<Reservation> findByStatutInAndDateExpirationBefore(List<StatusReservation> statuts, Date date);
}
