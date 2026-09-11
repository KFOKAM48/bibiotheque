package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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

    private Books livre;
    private Users adherent;

    @BeforeEach
    public void setUp() {
        // Créer un livre indisponible
        livre = new Books();
        livre.setBookId(1);
        livre.setBookName("L1");
        livre.setNoOfCopies(0);

        // Créer un adhérent
        adherent = new Users();
        adherent.setUserId(1);
        adherent.setUsername("A1");
        adherent.setName("Reservataire");

        // Simuler l'utilisateur connecté (ADHERENT)
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "A1", null, Collections.singletonList(new SimpleGrantedAuthority("ADHERENT"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    // ============================================
    // TEST RG-03 : Limite de 3 réservations
    // ============================================

    @Test
    public void unAdherentAvecDeuxReservationsActivesPeutEnCreerUneTroisieme() {
        // Arrange
        when(usersRepository.findByUsername("A1")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livre));
        when(reservationRepository.existsByAdherentAndLivreAndStatutNotIn(any(), any(), any()))
                .thenReturn(false);
        // 2 réservations actives
        when(reservationRepository.countByAdherentAndStatutNotIn(any(), any()))
                .thenReturn(2L);
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setLivreId(1);

        // Act
        ReservationResponseDTO response = reservationService.creerReservation(request);

        // Assert
        assertNotNull(response);
        verify(reservationRepository, times(1)).save(any(Reservation.class));
    }

    @Test
    public void unAdherentAvecTroisReservationsActivesNePeutPasEnCreerUneQuatrieme() {
        // Arrange
        when(usersRepository.findByUsername("A1")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livre));
        when(reservationRepository.existsByAdherentAndLivreAndStatutNotIn(any(), any(), any()))
                .thenReturn(false);
        // 3 réservations actives
        when(reservationRepository.countByAdherentAndStatutNotIn(any(), any()))
                .thenReturn(3L);

        ReservationRequestDTO request = new ReservationRequestDTO();
        request.setLivreId(1);

        // Act & Assert
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> reservationService.creerReservation(request)
        );

        assertTrue(exception.getMessage().contains("RG-03"));
        verify(reservationRepository, never()).save(any(Reservation.class));
    }
}