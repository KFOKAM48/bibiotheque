package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatut(StatutReservation statut);

    List<Reservation> findByAdherent_UserId(Integer adherentId);

    List<Reservation> findByAdherent_UserIdAndStatut(Integer adherentId, StatutReservation statut);

    // RG-02 : une seule réservation active par (adhérent, livre)
    List<Reservation> findByAdherent_UserIdAndLivre_BookIdAndStatutIn(
            Integer adherentId, Integer livreId, List<StatutReservation> statuts);

    // RG-03 : max 3 réservations actives par adhérent, tous livres confondus
    List<Reservation> findByAdherent_UserIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);
}