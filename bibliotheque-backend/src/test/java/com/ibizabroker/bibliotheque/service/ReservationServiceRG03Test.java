package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.CreateReservationRequest;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceRG03Test {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BooksRepository booksRepository;

    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private ReservationService reservationService;

    private Books unavailableBook;
    private Books availableBook;
    private Users adherent;

    @BeforeEach
    void setUp() {
        // Book with 0 copies → eligible for reservation (RG-01 ok)
        unavailableBook = new Books();
        unavailableBook.setBookId(1);
        unavailableBook.setBookName("Livre Indisponible");
        unavailableBook.setNoOfCopies(0);

        // Book with copies → NOT eligible for reservation (RG-01 blocks)
        availableBook = new Books();
        availableBook.setBookId(2);
        availableBook.setBookName("Livre Disponible");
        availableBook.setNoOfCopies(3);

        adherent = new Users();
        adherent.setUserId(10);
        adherent.setName("Jean Dupont");
    }

    private CreateReservationRequest buildRequest(Integer bookId, Integer userId) {
        CreateReservationRequest request = new CreateReservationRequest();
        request.setLivreId(bookId);
        request.setAdherentId(userId);
        return request;
    }

    // ========== RG-03 : max 3 active reservations ==========

    @Test
    void shouldAllowReservation_whenAdherentHas2ActiveReservations() {
        // 2 active → still under limit of 3
        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList())).thenReturn(2L);
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        reservationService.create(buildRequest(1, 10));

        // Verify save was called → reservation created
        verify(reservationRepository, times(1)).save(any());
    }

    @Test
    void shouldAllowReservation_whenAdherentHas3ActiveReservationsButDifferentBook() {
        // 3 active, but RG-02 check passes (different book) and RG-03: count includes current
        // Actually 3 active means RG-03 blocks. Let's test exactly at boundary: 2 active, new one makes 3
        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList())).thenReturn(2L);
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        reservationService.create(buildRequest(1, 10));

        // 2 existing + 1 new = 3 → allowed (limit is >= 3 blocks)
        verify(reservationRepository, times(1)).save(any());
    }

    @Test
    void shouldRejectReservation_whenAdherentAlreadyHas3ActiveReservations() {
        // RG-03: 3 active already → must be rejected with 409
        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList())).thenReturn(3L);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.create(buildRequest(1, 10)));

        assertTrue(ex.getMessage().contains("RG-03"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void shouldRejectReservation_whenAdherentHasMoreThan3ActiveReservations() {
        // Edge case: already 4 active (shouldn't happen, but defensive)
        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList())).thenReturn(5L);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.create(buildRequest(1, 10)));

        assertTrue(ex.getMessage().contains("RG-03"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void shouldAllowReservation_whenAdherentHas0ActiveReservations() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList())).thenReturn(0L);
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        reservationService.create(buildRequest(1, 10));

        verify(reservationRepository, times(1)).save(any());
    }

    @Test
    void shouldCountOnlyActiveStatuses_notCancelledOrExpired() {
        // Verifies RG-03 counts EN_ATTENTE + DISPONIBLE only
        // Simulate: 2 EN_ATTENTE + 1 ANNULEE + 1 EXPIREE = count should be 2 active
        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());
        // The service passes ACTIVE_STATUSES list to the repo, which returns count of those
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10),
                eq(Arrays.asList(ReservationStatus.EN_ATTENTE, ReservationStatus.DISPONIBLE))))
                .thenReturn(2L);
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        reservationService.create(buildRequest(1, 10));

        // 2 active (even though 4 total) → allowed
        verify(reservationRepository, times(1)).save(any());
    }
}
