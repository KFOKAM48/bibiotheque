package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    List<Reservation> findByStatus(ReservationStatus status);

    List<Reservation> findByMember_UserId(Integer userId);

    List<Reservation> findByStatusAndMember_UserId(ReservationStatus status, Integer userId);

    boolean existsByBook_BookIdAndMember_UserIdAndStatusIn(Integer bookId, Integer userId,
                                                          Collection<ReservationStatus> statuses);

    long countByMember_UserIdAndStatusIn(Integer userId, Collection<ReservationStatus> statuses);

    Optional<Reservation> findFirstByBook_BookIdAndStatusOrderByReservationDateAsc(Integer bookId,
                                                                                  ReservationStatus status);

    List<Reservation> findByStatusInAndExpirationDateBefore(Collection<ReservationStatus> statuses,
                                                            LocalDateTime date);

}
