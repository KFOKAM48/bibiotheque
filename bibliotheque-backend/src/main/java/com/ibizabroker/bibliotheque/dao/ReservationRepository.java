package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Date;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation,Long> {
    @Query("SELECT r FROM Reservation r " +
            "WHERE (:statut IS NULL OR r.statut = :statut) " +
            "AND (:adherentId IS NULL OR r.adherent.userId = :adherentId) " +
            "ORDER BY r.dateReservation DESC")
    List<Reservation> search(@Param("statut") ReservationEnum statut,
                             @Param("adherentId") Integer adherentId);

    List<Reservation> findByAdherent_UserIdAndLivre_BookIdAndStatutIn(
            Integer adherentId, Integer bookId, Collection<ReservationEnum> statuts);

    long countByAdherent_UserIdAndStatutIn(Integer adherentId, Collection<ReservationEnum> statuts);
    List<Reservation> findByStatut(ReservationEnum statut);

    List<Reservation> findByStatutInAndDateExpirationBefore(Collection<ReservationEnum> statuts, Date date);
}
