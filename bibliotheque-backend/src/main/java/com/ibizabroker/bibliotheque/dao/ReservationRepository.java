package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByAdherentUserId(Integer adherentId);

    List<Reservation> findByStatut(ReservationStatut statut);

    List<Reservation> findByAdherentUserIdAndStatut(Integer adherentId, ReservationStatut statut);

    long countByAdherentUserIdAndStatutIn(Integer adherentId, List<ReservationStatut> statuts);

    /**
     * Trouve les réservations EN_ATTENTE ou DISPONIBLE dont la date d'expiration est dépassée.
     * Utilisé par le scheduler automatique pour les passer en EXPIREE.
     */
    @Query("SELECT r FROM Reservation r WHERE r.statut IN ('EN_ATTENTE', 'DISPONIBLE') AND r.dateExpiration < :maintenant")
    List<Reservation> findReservationsPassees(@Param("maintenant") Date maintenant);
}
