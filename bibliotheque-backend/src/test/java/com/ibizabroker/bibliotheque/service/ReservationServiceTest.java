package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private BooksRepository booksRepository;
    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private ReservationService reservationService;

    private Books livreIndisponible() {
        Books livre = new Books();
        livre.setBookId(1);
        livre.setNoOfCopies(0);
        return livre;
    }

    @Test
    void unAdherentAyantDeuxReservationsActivesPeutEnCreerUneTroisieme() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible()));
        when(reservationRepository.findByAdherentIdAndLivreIdAndStatutIn(eq(101), eq(1), any()))
            .thenReturn(Collections.emptyList());
        when(reservationRepository.findByAdherentIdAndStatutIn(eq(101), any()))
            .thenReturn(Arrays.asList(new Reservation(), new Reservation()));
        when(reservationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Reservation resultat = reservationService.creerReservation(1, 101);

        assertEquals(StatutReservation.EN_ATTENTE, resultat.getStatut());
    }

    @Test
    void unAdherentAyantTroisReservationsActivesRecoitUnRefus() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible()));
        when(reservationRepository.findByAdherentIdAndLivreIdAndStatutIn(eq(101), eq(1), any()))
            .thenReturn(Collections.emptyList());
        when(reservationRepository.findByAdherentIdAndStatutIn(eq(101), any()))
            .thenReturn(Arrays.asList(new Reservation(), new Reservation(), new Reservation()));

        assertThrows(ConflictException.class, () -> reservationService.creerReservation(1, 101));
    }
}