package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.entity.Books;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    // Trouver les réservations actives (non annulées, non expirées, non honorées)
    List<Reservation> findByAdherentAndStatutNotIn(Users adherent, List<ReservationStatus> statuts);

    // Compter les réservations actives d'un adhérent
    long countByAdherentAndStatutNotIn(Users adherent, List<ReservationStatus> statuts);

    // Vérifier si une réservation active existe pour ce livre et cet adhérent
    boolean existsByAdherentAndLivreAndStatutNotIn(Users adherent, Books livre, List<ReservationStatus> statuts);

    // Trouver toutes les réservations d'un adhérent
    List<Reservation> findByAdherent(Users adherent);

    // Trouver toutes les réservations avec un statut donné
    List<Reservation> findByStatut(ReservationStatus statut);
}