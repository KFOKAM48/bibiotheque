package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.CompteurReservationsDto;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDto;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.AccesRefuseException;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Cloisonnement : hors administrateur, un adhérent n'accède qu'à ses propres réservations.
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceSecuriteTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BooksRepository booksRepository;

    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        Users adherent = new Users();
        adherent.setUserId(2);
        adherent.setName("Marie Dupont");
        adherent.setUsername("marie");

        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "marie", null, Collections.singletonList(new SimpleGrantedAuthority("ROLE_User"))));

        when(usersRepository.findByUsername("marie")).thenReturn(Optional.of(adherent));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createReservation_refusePourUnAutreAdherent() {
        ReservationRequestDto requete = new ReservationRequestDto();
        requete.setLivreId(1);
        requete.setAdherentId(7);

        assertThrows(AccesRefuseException.class, () -> reservationService.createReservation(requete));

        verify(booksRepository, never()).findById(any());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void getCompteursReservationsActives_neRenvoieQueCeluiDuConnecte() {
        when(reservationRepository.countByAdherentUserIdAndStatutIn(2, StatutReservation.ACTIFS)).thenReturn(3L);

        List<CompteurReservationsDto> compteurs = reservationService.getCompteursReservationsActives();

        assertEquals(1, compteurs.size());
        assertEquals(2, compteurs.get(0).getAdherentId());
        assertEquals(3L, compteurs.get(0).getReservationsActives());
        verify(usersRepository, never()).findAll();
    }

    @Test
    void getAllReservations_ignoreLAdherentDemandeEtRetourneCellesDuConnecte() {
        reservationService.getAllReservations(null, 7);

        verify(reservationRepository).findByAdherentUserId(2);
        verify(reservationRepository, never()).findByAdherentUserId(7);
    }
}
