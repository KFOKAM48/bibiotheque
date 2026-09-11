package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.enums.StatutReservation;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitaire de la couche service, sans base : le repository est mocké.
 * La règle sous test est RG-03 (limite de 3 réservations actives).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RG-03 : limite de 3 réservations actives par adhérent")
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BooksRepository booksRepository;

    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private ReservationService reservationService;

    private Users adherent;
    private Books livre;

    @BeforeEach
    void setUp() {
        adherent = new Users();
        adherent.setUserId(2);
        adherent.setUsername("a1");

        livre = new Books();
        livre.setBookId(11);
        livre.setNoOfCopies(0);

        // Adhérent connecté, comme si le token venait d'être validé.
        // Aucun rôle : c'est un ADHERENT simple.
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken("a1", null, Collections.emptySet());
        SecurityContextHolder.getContext().setAuthentication(auth);

        lenient().when(usersRepository.findByUsername("a1")).thenReturn(Optional.of(adherent));
    }

    private ReservationRequest requete() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(11);
        request.setAdherentId(2);
        return request;
    }

    @Test
    @DisplayName("un adhérent ayant 2 réservations actives peut en créer une troisième")
    void unAdherentAvecDeuxReservationsActivesPeutEnCreerUneTroisieme() {
        when(booksRepository.findById(11)).thenReturn(Optional.of(livre));
        when(usersRepository.findById(2)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByLivreBookIdAndAdherentUserIdAndStatutIn(anyInt(), anyInt(), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(2), anyList()))
                .thenReturn(2L);
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = reservationService.creerReservation(requete());

        assertEquals(StatutReservation.EN_ATTENTE, response.getStatut());
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    @DisplayName("un adhérent ayant 3 réservations actives reçoit un refus en 409")
    void unAdherentAvecTroisReservationsActivesRecoitUnRefus() {
        when(booksRepository.findById(11)).thenReturn(Optional.of(livre));
        when(usersRepository.findById(2)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByLivreBookIdAndAdherentUserIdAndStatutIn(anyInt(), anyInt(), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(2), anyList()))
                .thenReturn(3L);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> reservationService.creerReservation(requete()));

        assertTrue(exception.getMessage().contains("limite de 3 réservations actives"));
        verify(reservationRepository, never()).save(any(Reservation.class));
    }
}
