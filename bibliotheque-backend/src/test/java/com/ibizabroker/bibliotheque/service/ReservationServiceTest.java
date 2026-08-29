package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.dto.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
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

    private Books livreIndisponible;
    private Books livreDisponible;
    private Users adherent;

    @BeforeEach
    void setUp() {
        livreIndisponible = new Books();
        livreIndisponible.setBookId(1);
        livreIndisponible.setBookName("Le Petit Prince");
        livreIndisponible.setNoOfCopies(0); // Indisponible

        livreDisponible = new Books();
        livreDisponible.setBookId(2);
        livreDisponible.setBookName("L'Étranger");
        livreDisponible.setNoOfCopies(3); // Disponible

        adherent = new Users();
        adherent.setUserId(10);
        adherent.setName("Jean Dupont");
    }

    // ==================== RG-01 Tests ====================

    @Test
    void createReservation_RG01_bookAvailable_throwsConflict() {
        // Arrange
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(2);
        request.setAdherentId(10);

        when(booksRepository.findById(2)).thenReturn(Optional.of(livreDisponible));

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.createReservation(request));
        assertTrue(ex.getMessage().contains("RG-01"));
        assertTrue(ex.getMessage().contains("disponible"));
    }

    @Test
    void createReservation_RG01_bookUnavailable_proceedsToNextCheck() {
        // Arrange
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(1);
            return r;
        });

        // Act
        ReservationResponse response = reservationService.createReservation(request);

        // Assert
        assertNotNull(response);
        assertEquals(StatutReservation.EN_ATTENTE, response.getStatut());
    }

    // ==================== RG-02 Tests ====================

    @Test
    void createReservation_RG02_existingActiveReservation_throwsConflict() {
        // Arrange
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        Reservation existingReservation = new Reservation();
        existingReservation.setId(99);
        existingReservation.setStatut(StatutReservation.EN_ATTENTE);

        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.of(existingReservation));

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.createReservation(request));
        assertTrue(ex.getMessage().contains("RG-02"));
    }

    // ==================== RG-03 Tests ====================

    @Test
    void createReservation_RG03_maxReservationsReached_throwsConflict() {
        // Arrange
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(3L);

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.createReservation(request));
        assertTrue(ex.getMessage().contains("RG-03"));
    }

    // ==================== RG-04 Tests ====================

    @Test
    void createReservation_RG04_datesCalculatedServerSide() {
        // Arrange
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(1);
            return r;
        });

        // Act
        ReservationResponse response = reservationService.createReservation(request);

        // Assert
        assertNotNull(response.getDateReservation());
        assertNotNull(response.getDateExpiration());

        // Vérifier que dateExpiration = dateReservation + 7 jours
        Calendar cal = Calendar.getInstance();
        cal.setTime(response.getDateReservation());
        cal.add(Calendar.DAY_OF_MONTH, 7);
        Date expectedExpiration = cal.getTime();

        assertEquals(expectedExpiration, response.getDateExpiration());
    }

    // ==================== RG-05 Tests ====================

    @Test
    void annulerReservation_RG05_enAttente_becomesAnnulee() {
        // Arrange
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setLivre(livreIndisponible);
        reservation.setAdherent(adherent);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        ReservationResponse response = reservationService.annulerReservation(1);

        // Assert
        assertEquals(StatutReservation.ANNULEE, response.getStatut());
    }

    @Test
    void annulerReservation_RG05_disponible_becomesAnnulee() {
        // Arrange
        Reservation reservation = new Reservation();
        reservation.setId(2);
        reservation.setStatut(StatutReservation.DISPONIBLE);
        reservation.setLivre(livreIndisponible);
        reservation.setAdherent(adherent);

        when(reservationRepository.findById(2)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        ReservationResponse response = reservationService.annulerReservation(2);

        // Assert
        assertEquals(StatutReservation.ANNULEE, response.getStatut());
    }

    @Test
    void annulerReservation_RG05_honoree_throwsConflict() {
        // Arrange
        Reservation reservation = new Reservation();
        reservation.setId(3);
        reservation.setStatut(StatutReservation.HONOREE);

        when(reservationRepository.findById(3)).thenReturn(Optional.of(reservation));

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.annulerReservation(3));
        assertTrue(ex.getMessage().contains("RG-05"));
    }

    @Test
    void annulerReservation_RG06_expiree_throwsConflict() {
        // Arrange
        Reservation reservation = new Reservation();
        reservation.setId(4);
        reservation.setStatut(StatutReservation.EXPIREE);

        when(reservationRepository.findById(4)).thenReturn(Optional.of(reservation));

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.annulerReservation(4));
        assertTrue(ex.getMessage().contains("RG-05"));
    }

    @Test
    void annulerReservation_RG06_alreadyAnnulee_throwsConflict() {
        // Arrange
        Reservation reservation = new Reservation();
        reservation.setId(5);
        reservation.setStatut(StatutReservation.ANNULEE);

        when(reservationRepository.findById(5)).thenReturn(Optional.of(reservation));

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.annulerReservation(5));
        assertTrue(ex.getMessage().contains("RG-05"));
    }

    // ==================== 404 Tests ====================

    @Test
    void createReservation_bookNotFound_throwsNotFound() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(999);
        request.setAdherentId(10);

        when(booksRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> reservationService.createReservation(request));
    }

    @Test
    void createReservation_userNotFound_throwsNotFound() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(999);

        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> reservationService.createReservation(request));
    }

    @Test
    void getReservationById_notFound_throwsNotFound() {
        when(reservationRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> reservationService.getReservationById(999));
    }

    // ==================== Delete Tests ====================

    @Test
    void deleteReservation_validId_deletesSuccessfully() {
        Reservation reservation = new Reservation();
        reservation.setId(1);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        doNothing().when(reservationRepository).delete(reservation);

        assertDoesNotThrow(() -> reservationService.deleteReservation(1));
        verify(reservationRepository, times(1)).delete(reservation);
    }

    @Test
    void deleteReservation_notFound_throwsNotFound() {
        when(reservationRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> reservationService.deleteReservation(999));
    }

    // ==================== Filtering Tests ====================

    @Test
    void getAllReservations_withFilters_returnsFilteredList() {
        Reservation r = new Reservation();
        r.setId(1);
        r.setStatut(StatutReservation.EN_ATTENTE);
        r.setLivre(livreIndisponible);
        r.setAdherent(adherent);

        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentAndStatut(adherent, StatutReservation.EN_ATTENTE))
                .thenReturn(Collections.singletonList(r));

        List<ReservationResponse> responses = reservationService.getAllReservations("EN_ATTENTE", 10);

        assertEquals(1, responses.size());
        assertEquals(StatutReservation.EN_ATTENTE, responses.get(0).getStatut());
    }
}
