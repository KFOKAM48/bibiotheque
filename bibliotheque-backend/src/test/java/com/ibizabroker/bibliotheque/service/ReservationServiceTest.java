package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDto;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifie RG-03 : un adherent ne peut pas depasser 3 reservations actives simultanees.
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BooksRepository booksRepository;

    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private ReservationService reservationService;

    private ReservationRequestDto request;

    @BeforeEach
    void setUp() {
        Books unavailableBook = new Books();
        unavailableBook.setBookId(1);
        unavailableBook.setBookName("Dune");
        unavailableBook.setNoOfCopies(0);

        Users member = new Users();
        member.setUserId(7);
        member.setName("Steve");

        request = new ReservationRequestDto();
        request.setBookId(1);
        request.setMemberId(7);

        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(7)).thenReturn(Optional.of(member));
        when(reservationRepository.existsByBook_BookIdAndMember_UserIdAndStatusIn(
                anyInt(), anyInt(), anyCollection())).thenReturn(false);
    }

    @Test
    @DisplayName("RG-03 : une 4e reservation active est refusee et nomme la regle")
    void shouldRejectWhenMemberAlreadyHasThreeActiveReservations() {
        when(reservationRepository.countByMember_UserIdAndStatusIn(anyInt(), anyCollection()))
                .thenReturn(3L);

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.createReservation(request));

        assertTrue(exception.getMessage().startsWith("RG-03"),
                "Le message doit nommer la regle enfreinte : " + exception.getMessage());
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    @DisplayName("RG-03 : une 3e reservation active reste acceptee")
    void shouldAcceptWhenMemberHasLessThanThreeActiveReservations() {
        when(reservationRepository.countByMember_UserIdAndStatusIn(anyInt(), anyCollection()))
                .thenReturn(2L);
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponseDto response = reservationService.createReservation(request);

        assertEquals(ReservationStatus.EN_ATTENTE, response.getStatus());
        verify(reservationRepository).save(any(Reservation.class));
    }
}
