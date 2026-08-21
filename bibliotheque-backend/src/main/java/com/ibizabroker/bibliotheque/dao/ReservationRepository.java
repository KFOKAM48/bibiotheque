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

    List<Reservation> findByStatutAndAdherent_UserId(StatutReservation statut, Integer adherentId);

    // RG-03 : compte/liste les réservations actives (EN_ATTENTE ou DISPONIBLE) d'un adhérent
    List<Reservation> findByAdherent_UserIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);

    // RG-02 : une seule réservation active par adhérent et par livre
    List<Reservation> findByLivre_BookIdAndAdherent_UserIdAndStatutIn(Integer livreId, Integer adherentId, List<StatutReservation> statuts);
}