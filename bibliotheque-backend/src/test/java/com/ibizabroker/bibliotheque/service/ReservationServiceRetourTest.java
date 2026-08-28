package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RG-07 : le retour d'un exemplaire rend disponibles les réservations en attente de ce livre.
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceRetourTest {

    @Mock
    private ReservationRepository reservationRepository;

    @InjectMocks
    private ReservationService reservationService;

    @Test
    void signalerRetourLivre_passeLesReservationsEnAttenteADisponible() {
        Reservation ancienne = reservation(LocalDateTime.now().minusDays(5));
        Reservation recente = reservation(LocalDateTime.now().minusDays(1));
        when(reservationRepository.findByLivreBookIdAndStatut(1, StatutReservation.EN_ATTENTE))
                .thenReturn(Arrays.asList(ancienne, recente));

        assertEquals(2, reservationService.signalerRetourLivre(1));

        assertEquals(StatutReservation.DISPONIBLE, ancienne.getStatut());
        assertEquals(StatutReservation.DISPONIBLE, recente.getStatut());
        verify(reservationRepository).saveAll(anyList());
    }

    @Test
    void signalerRetourLivre_recalculeLaDateExpirationADaterDuRetour() {
        Reservation presqueExpiree = reservation(LocalDateTime.now().minusDays(6));
        when(reservationRepository.findByLivreBookIdAndStatut(1, StatutReservation.EN_ATTENTE))
                .thenReturn(Collections.singletonList(presqueExpiree));

        LocalDateTime avantRetour = LocalDateTime.now();
        reservationService.signalerRetourLivre(1);

        // La date d'expiration repart pour 7 jours pleins à compter du retour.
        assertTrue(presqueExpiree.getDateExpiration().isAfter(avantRetour.plusDays(6)));
    }

    @Test
    void signalerRetourLivre_neToucheARienSansReservationEnAttente() {
        when(reservationRepository.findByLivreBookIdAndStatut(1, StatutReservation.EN_ATTENTE))
                .thenReturn(Collections.emptyList());

        assertEquals(0, reservationService.signalerRetourLivre(1));

        verify(reservationRepository).saveAll(Collections.emptyList());
    }

    private Reservation reservation(LocalDateTime dateReservation) {
        Books livre = new Books();
        livre.setBookId(1);
        livre.setBookName("Le Petit Prince");

        Users adherent = new Users();
        adherent.setUserId(2);
        adherent.setName("Marie Dupont");

        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(dateReservation);
        reservation.setDateExpiration(dateReservation.plusDays(7));
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        return reservation;
    }
}
