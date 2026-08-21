package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatut(ReservationStatut statut);

    List<Reservation> findByAdherentUserId(Integer userId);

    List<Reservation> findByAdherentUserIdAndStatut(Integer userId, ReservationStatut statut);

    List<Reservation> findByLivreBookIdAndAdherentUserIdAndStatutIn(
            Integer bookId, Integer userId, List<ReservationStatut> statuts);

    long countByAdherentUserIdAndStatutIn(Integer userId, List<ReservationStatut> statuts);
}
