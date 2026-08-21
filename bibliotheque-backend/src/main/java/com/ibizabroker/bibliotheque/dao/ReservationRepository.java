package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByAdherentUserId(Integer adherentId);

    List<Reservation> findByStatut(ReservationStatut statut);

    List<Reservation> findByAdherentUserIdAndStatut(Integer adherentId, ReservationStatut statut);

    long countByAdherentUserIdAndStatutIn(Integer adherentId, List<ReservationStatut> statuts);

    long countByAdherentUserIdAndLivreBookIdAndStatutIn(Integer adherentId, Integer livreId, List<ReservationStatut> statuts);

    // Bonus : réservations dont la date d'expiration est dépassée et toujours actives
    List<Reservation> findByStatutInAndDateExpirationBefore(List<ReservationStatut> statuts, Date date);

    // Bonus : toutes les réservations dont la date d'expiration est dépassée
    List<Reservation> findByDateExpirationBefore(Date date);
}
