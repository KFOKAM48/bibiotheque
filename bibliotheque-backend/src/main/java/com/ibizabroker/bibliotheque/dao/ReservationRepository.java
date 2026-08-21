package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    List<Reservation> findByUserId(Integer userId);
    List<Reservation> findByBookId(Integer bookId);
    List<Reservation> findByStatut(StatutReservation statut);
    List<Reservation> findByUserIdAndStatut(Integer userId, StatutReservation statut);
    List<Reservation> findByUserIdAndBookIdAndStatutIn(Integer userId, Integer bookId, List<StatutReservation> statuts);
    long countByUserIdAndStatutIn(Integer userId, List<StatutReservation> statuts);

    @Query("SELECT r FROM Reservation r WHERE r.statut IN ('EN_ATTENTE', 'DISPONIBLE') AND r.dateExpiration < :now")
    List<Reservation> findReservationsToExpire(@Param("now") Date now);
}
