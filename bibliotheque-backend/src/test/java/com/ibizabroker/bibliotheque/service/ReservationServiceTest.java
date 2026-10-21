package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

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

    private Books livreIndisponible;
    private Users adherent;
    private ReservationRequest dto;

    @BeforeEach
    void setUp() {
        livreIndisponible = new Books();
        livreIndisponible.setBookId(1);
        livreIndisponible.setBookName("Le Petit Prince");
        livreIndisponible.setNoOfCopies(0); // indisponible -> RG-01 ok

        adherent = new Users();
        adherent.setUserId(10);

        dto = new ReservationRequest();
        dto.setLivreId(1);
        dto.setAdherentId(10);
    }

    @Test
    void refuseLaReservationQuandLAdherentA3ReservationsActives() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherent_UserIdAndLivre_BookIdAndStatutIn(eq(10), eq(1), anyCollection()))
                .thenReturn(Collections.emptyList());
        // L'adherent a deja 3 reservations actives -> la 4e doit etre refusee
        when(reservationRepository.countByAdherent_UserIdAndStatutIn(eq(10), anyCollection()))
                .thenReturn(3L);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> reservationService.creerReservation(dto));

        assertTrue(exception.getMessage().contains("RG-03"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void autoriseLaReservationQuandLAdherentA2ReservationsActives() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherent_UserIdAndLivre_BookIdAndStatutIn(eq(10), eq(1), anyCollection()))
                .thenReturn(Collections.emptyList());
        // L'adherent a seulement 2 reservations actives -> la 3e doit passer
        when(reservationRepository.countByAdherent_UserIdAndStatutIn(eq(10), anyCollection()))
                .thenReturn(2L);
        when(reservationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> reservationService.creerReservation(dto));
        verify(reservationRepository, times(1)).save(any());
    }

}
