package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Statut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatut(Statut statut);

    List<Reservation> findByAdherentId(Integer adherentId);

    List<Reservation> findByAdherentIdAndStatut(Integer adherentId, Statut statut);

    boolean existsByLivreIdAndAdherentIdAndStatutIn(Integer livreId, Integer adherentId, List<Statut> statuts);

    long countByAdherentIdAndStatutIn(Integer adherentId, List<Statut> statuts);

    // Bonus : support du passage automatique en EXPIREE
    List<Reservation> findByStatutInAndDateExpirationBefore(List<Statut> statuts, LocalDateTime seuil);
}
