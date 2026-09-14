package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationCreateRequest;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.ReservationStatus;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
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
        reservationService = new ReservationService(reservationRepository, booksRepository, usersRepository);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "adherent", null, Collections.singleton(new SimpleGrantedAuthority("ROLE_ADHERENT"))));
    }

    @org.junit.jupiter.api.AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void create_allowsThirdActiveReservation_forSameAdherent() {
        Books livreIndisponible = unavailableBook();
        Users adherent = adherent();
        ReservationCreateRequest request = request();

        when(usersRepository.findByUsername("adherent")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(10)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.existsByLivreBookIdAndAdherentUserIdAndStatutIn(
                eq(10), eq(7), anyList())).thenReturn(false);
        when(reservationRepository.countByAdherentUserIdAndStatutIn(7,
                Arrays.asList(ReservationStatus.EN_ATTENTE, ReservationStatus.DISPONIBLE))).thenReturn(2L);
        when(reservationRepository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> reservationService.create(request));
        verify(reservationRepository).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void create_refusesFourthActiveReservation_forSameAdherent() {
        Books livreIndisponible = unavailableBook();
        Users adherent = adherent();
        ReservationCreateRequest request = request();

        when(usersRepository.findByUsername("adherent")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(10)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.existsByLivreBookIdAndAdherentUserIdAndStatutIn(
                eq(10), eq(7), anyList())).thenReturn(false);
        when(reservationRepository.countByAdherentUserIdAndStatutIn(7,
                Arrays.asList(ReservationStatus.EN_ATTENTE, ReservationStatus.DISPONIBLE))).thenReturn(3L);

        assertThrows(BusinessRuleException.class, () -> reservationService.create(request));

        verify(reservationRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private Books unavailableBook() {
        Books livre = new Books();
        livre.setBookId(10);
        livre.setNoOfCopies(0);
        return livre;
    }

    private Users adherent() {
        Users adherent = new Users();
        adherent.setUserId(7);
        return adherent;
    }

    private ReservationCreateRequest request() {
        ReservationCreateRequest request = new ReservationCreateRequest();
        request.setLivreId(10);
        // Ce champ est délibérément différent : le service doit l'ignorer pour
        // l'adhérent authentifié (RS-04).
        request.setAdherentId(99);
        return request;
    }
}
