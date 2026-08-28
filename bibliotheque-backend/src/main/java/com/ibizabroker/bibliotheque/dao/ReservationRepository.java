package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatut(ReservationStatut statut);

    List<Reservation> findByAdherentUserId(Integer adherentId);

    List<Reservation> findByStatutAndAdherentUserId(ReservationStatut statut, Integer adherentId);

    long countByAdherentUserIdAndStatutIn(Integer adherentId, List<ReservationStatut> statuts);

    boolean existsByAdherentUserIdAndLivreBookIdAndStatutIn(Integer adherentId, Integer livreId, List<ReservationStatut> statuts);
}
