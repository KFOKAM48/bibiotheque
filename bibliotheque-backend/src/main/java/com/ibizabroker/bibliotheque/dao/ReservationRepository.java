package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository
        extends JpaRepository<Reservation, Integer> {

    Optional<Reservation> findByLivreAndAdherentAndStatutIn(
            Books livre,
            Users adherent,
            List<ReservationStatus> statuts
    );

    List<Reservation> findByAdherentAndStatutIn(
            Users adherent,
            List<ReservationStatus> statuts
    );

    List<Reservation> findByStatut(
            ReservationStatus statut
    );

    List<Reservation> findByAdherent(
            Users adherent
    );

    List<Reservation> findByAdherentAndStatut(
            Users adherent,
            ReservationStatus statut
    );
}