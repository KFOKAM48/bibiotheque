package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatut(ReservationStatut statut);

    List<Reservation> findByAdherent_UserId(Integer adherentId);

    List<Reservation> findByStatutAndAdherent_UserId(ReservationStatut statut, Integer adherentId);

    boolean existsByLivreAndAdherentAndStatutIn(Books livre, Users adherent, Collection<ReservationStatut> statuts);

    long countByAdherentAndStatutIn(Users adherent, Collection<ReservationStatut> statuts);

    List<Reservation> findByStatutInAndDateExpirationBefore(Collection<ReservationStatut> statuts, LocalDateTime date);
}
