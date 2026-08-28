package com.ibizabroker.bibliotheque;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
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

    private Books bookIndisponible;
    private Users adherent;
    private ReservationRequest request;

    @BeforeEach
    void setUp() {
        // Livre indisponible (0 copies)
        bookIndisponible = new Books();
        bookIndisponible.setBookId(1);
        bookIndisponible.setBookName("Lire l'Ancien Testament");
        bookIndisponible.setNoOfCopies(0);

        // Adhérent
        adherent = new Users();
        adherent.setUserId(10);
        adherent.setName("Dupont Jean");
        adherent.setUsername("jdpon");

        // Requête de réservation
        request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);
    }

    // ══════════════════════════════════════════════════
    //  RG-03 : max 3 réservations actives simultanées
    // ══════════════════════════════════════════════════

    @Test
    @DisplayName("RG-03 — Créer une 4e réservation active doit échouer")
    void createReservation_with3ActiveReservations_shouldThrowConflict() {
        // ── Arrange ──
        when(booksRepository.findById(1)).thenReturn(Optional.of(bookIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));

        // RG-01 passe : livre indisponible
        // RG-02 passe : pas de réservation active sur ce livre
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());

        // RG-03 échoue : déjà 3 réservations actives
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList()))
                .thenReturn(3L);

        // ── Act & Assert ──
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> reservationService.createReservation(request)
        );

        assertTrue(exception.getMessage().contains("RG-03"),
                "Le message d'erreur doit mentionner RG-03");

        // Aucune sauvegarde ne doit avoir lieu
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    @DisplayName("RG-03 — Créer une réservation avec 2 actives existantes doit réussir")
    void createReservation_with2ActiveReservations_shouldSucceed() {
        // ── Arrange ──
        when(booksRepository.findById(1)).thenReturn(Optional.of(bookIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());

        // Seulement 2 réservations actives
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList()))
                .thenReturn(2L);

        Reservation saved = new Reservation();
        saved.setId(1);
        saved.setLivre(bookIndisponible);
        saved.setAdherent(adherent);
        saved.setStatut(StatutReservation.EN_ATTENTE);
        saved.setDateReservation(new Date());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, 7);
        saved.setDateExpiration(cal.getTime());

        when(reservationRepository.save(any(Reservation.class))).thenReturn(saved);

        // ── Act ──
        ReservationResponse response = reservationService.createReservation(request);

        // ── Assert ──
        assertNotNull(response);
        assertEquals(1, response.getId());
        assertEquals(1, response.getLivreId());
        assertEquals("Lire l'Ancien Testament", response.getLivreTitre());
        assertEquals(10, response.getAdherentId());
        assertEquals("Dupont Jean", response.getAdherentNom());
        assertEquals(StatutReservation.EN_ATTENTE, response.getStatut());
        verify(reservationRepository, times(1)).save(any(Reservation.class));
    }

    @Test
    @DisplayName("RG-03 — Créer une réservation avec exactement 3 actives doit échouer (>= 3)")
    void createReservation_withExactly3ActiveReservations_shouldThrowConflict() {
        // ── Arrange ──
        when(booksRepository.findById(1)).thenReturn(Optional.of(bookIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());

        // Exactement 3 réservations actives
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList()))
                .thenReturn(3L);

        // ── Act & Assert ──
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> reservationService.createReservation(request)
        );

        assertTrue(exception.getMessage().contains("RG-03"));
    }

    @Test
    @DisplayName("RG-03 — Créer une réservation sans active existante doit réussir")
    void createReservation_with0ActiveReservations_shouldSucceed() {
        // ── Arrange ──
        when(booksRepository.findById(1)).thenReturn(Optional.of(bookIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(eq(10), eq(1), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(10), anyList()))
                .thenReturn(0L);

        Reservation saved = new Reservation();
        saved.setId(1);
        saved.setLivre(bookIndisponible);
        saved.setAdherent(adherent);
        saved.setStatut(StatutReservation.EN_ATTENTE);
        saved.setDateReservation(new Date());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, 7);
        saved.setDateExpiration(cal.getTime());

        when(reservationRepository.save(any(Reservation.class))).thenReturn(saved);

        // ── Act ──
        ReservationResponse response = reservationService.createReservation(request);

        // ── Assert ──
        assertNotNull(response);
        assertEquals(StatutReservation.EN_ATTENTE, response.getStatut());
        verify(reservationRepository, times(1)).save(any(Reservation.class));
    }

    // ══════════════════════════════════════════════════
    //  RG-01 : réserver uniquement un livre indisponible
    // ══════════════════════════════════════════════════

    @Test
    @DisplayName("RG-01 — Réserver un livre disponible doit échouer")
    void createReservation_withAvailableBook_shouldThrowConflict() {
        // ── Arrange ──
        Books bookDisponible = new Books();
        bookDisponible.setBookId(2);
        bookDisponible.setBookName("Livre Disponible");
        bookDisponible.setNoOfCopies(3);

        when(booksRepository.findById(2)).thenReturn(Optional.of(bookDisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));

        ReservationRequest requestDispo = new ReservationRequest();
        requestDispo.setLivreId(2);
        requestDispo.setAdherentId(10);

        // ── Act & Assert ──
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> reservationService.createReservation(requestDispo)
        );

        assertTrue(exception.getMessage().contains("RG-01"));
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    // ══════════════════════════════════════════════════
    //  RG-05 : annulation si EN_ATTENTE ou DISPONIBLE
    // ══════════════════════════════════════════════════

    @Test
    @DisplayName("RG-05 — Annuler une réservation ANNULEE doit échouer")
    void annulerReservation_alreadyCancelled_shouldThrowConflict() {
        // ── Arrange ──
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(StatutReservation.ANNULEE);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        // ── Act & Assert ──
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> reservationService.annulerReservation(1)
        );

        assertTrue(exception.getMessage().contains("RG-06"));
    }

    @Test
    @DisplayName("RG-05 — Annuler une réservation EN_ATTENTE doit réussir")
    void annulerReservation_withPendingStatus_shouldSucceed() {
        // ── Arrange ──
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setLivre(bookIndisponible);
        reservation.setAdherent(adherent);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // ── Act ──
        ReservationResponse response = reservationService.annulerReservation(1);

        // ── Assert ──
        assertEquals(StatutReservation.ANNULEE, response.getStatut());
    }

    @Test
    @DisplayName("Lister avec un adhérent inconnu doit renvoyer 404")
    void listReservations_withUnknownUser_shouldThrowNotFound() {
        when(usersRepository.findById(999)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> reservationService.listReservations(999, null)
        );

        assertTrue(exception.getMessage().contains("999"));
        verifyNoInteractions(reservationRepository);
    }
}
