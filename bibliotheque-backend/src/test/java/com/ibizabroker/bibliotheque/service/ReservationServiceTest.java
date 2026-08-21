package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BooksRepository booksRepository;

    @Mock
    private UsersRepository usersRepository;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService();
        ReflectionTestUtils.setField(reservationService, "reservationRepository", reservationRepository);
        ReflectionTestUtils.setField(reservationService, "booksRepository", booksRepository);
        ReflectionTestUtils.setField(reservationService, "usersRepository", usersRepository);
    }

    @Test
    void creerReservationRefuseQuandAdherentADejaTroisReservationsActives() {
        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setLivreId(10);
        request.setAdherentId(20);

        Books livreIndisponible = new Books();
        livreIndisponible.setBookId(10);
        livreIndisponible.setBookName("Clean Code");
        livreIndisponible.setNoOfCopies(0);

        Users adherent = new Users();
        adherent.setUserId(20);
        adherent.setName("Adherent Test");

        List<StatutReservation> statutsActifs =
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE);

        when(booksRepository.findById(10)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(20)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByLivre_BookIdAndAdherent_UserIdAndStatutIn(
                eq(10), eq(20), eq(statutsActifs))).thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherent_UserIdAndStatutIn(20, statutsActifs)).thenReturn(3L);

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> reservationService.creerReservation(request));

        assertTrue(exception.getMessage().contains("RG-03"));
        verify(reservationRepository, never()).save(any(Reservation.class));
    }
}
