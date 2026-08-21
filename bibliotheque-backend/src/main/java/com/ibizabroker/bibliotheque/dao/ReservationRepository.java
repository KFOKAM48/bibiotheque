package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatut(StatutReservation statut);

    List<Reservation> findByAdherent_UserId(Integer adherentId);

    List<Reservation> findByAdherent_UserIdAndStatut(Integer adherentId, StatutReservation statut);

    // RG-02 : une seule reservation active (EN_ATTENTE ou DISPONIBLE) par
    // couple (adherent, livre). "In" car on passe la liste des 2 statuts actifs.
    Optional<Reservation> findFirstByAdherent_UserIdAndLivre_BookIdAndStatutIn(
            Integer adherentId, Integer livreId, List<StatutReservation> statutsActifs);

    // RG-03 : au plus 3 reservations actives simultanees, tous livres confondus,
    // pour un meme adherent.
    long countByAdherent_UserIdAndStatutIn(Integer adherentId, List<StatutReservation> statutsActifs);
}
