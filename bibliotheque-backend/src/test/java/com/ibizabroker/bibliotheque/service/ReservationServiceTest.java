package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.RegleGestionException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RG-03 : un adhérent ne peut pas dépasser 3 réservations actives simultanées.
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

    private ReservationRequestDto requete;

    @BeforeEach
    void setUp() {
        // Le cloisonnement laisse l'administrateur réserver pour n'importe quel adhérent.
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin", null, Collections.singletonList(new SimpleGrantedAuthority("ROLE_Admin"))));

        Books livre = new Books();
        livre.setBookId(1);
        livre.setBookName("Le Petit Prince");
        livre.setNoOfCopies(0);

        Users adherent = new Users();
        adherent.setUserId(2);
        adherent.setName("Marie Dupont");

        requete = new ReservationRequestDto();
        requete.setLivreId(1);
        requete.setAdherentId(2);

        when(booksRepository.findById(1)).thenReturn(Optional.of(livre));
        when(usersRepository.findById(2)).thenReturn(Optional.of(adherent));
        when(reservationRepository.existsByAdherentUserIdAndLivreBookIdAndStatutIn(
                eq(2), eq(1), eq(StatutReservation.ACTIFS))).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createReservation_refuseAuDelaDeTroisReservationsActives() {
        when(reservationRepository.countByAdherentUserIdAndStatutIn(2, StatutReservation.ACTIFS)).thenReturn(3L);

        RegleGestionException exception = assertThrows(RegleGestionException.class,
                () -> reservationService.createReservation(requete));

        assertTrue(exception.getMessage().startsWith("RG-03"));
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void createReservation_accepteLaTroisiemeReservationActive() {
        when(reservationRepository.countByAdherentUserIdAndStatutIn(2, StatutReservation.ACTIFS)).thenReturn(2L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setReservationId(10);
            return reservation;
        });

        assertEquals(StatutReservation.EN_ATTENTE, reservationService.createReservation(requete).getStatut());
        verify(reservationRepository).save(any(Reservation.class));
    }
}
