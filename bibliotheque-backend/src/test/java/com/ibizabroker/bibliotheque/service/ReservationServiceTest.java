package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
        livreIndisponible.setBookName("Livre Indisponible");
        livreIndisponible.setNoOfCopies(0);

        livreDisponible = new Books();
        livreDisponible.setBookId(2);
        livreDisponible.setBookName("Livre Disponible");
        livreDisponible.setNoOfCopies(3);

        adherent = new Users();
        adherent.setUserId(1);
        adherent.setUsername("jean");
        adherent.setName("Jean Dupont");
    }

    // ========== RG-01 : On ne peut réserver qu'un livre indisponible ==========

    @Test
    void creerReservation_livreDisponible_doitEchouer() {
        when(booksRepository.findById(2)).thenReturn(Optional.of(livreDisponible));
        when(usersRepository.findById(1)).thenReturn(Optional.of(adherent));

        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(2);
        dto.setAdherentId(1);

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.creerReservation(dto));
        assertTrue(exception.getMessage().contains("RG-01"));
    }

    @Test
    void creerReservation_livreIndisponible_doitReussir() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(1)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.EN_ATTENTE))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.DISPONIBLE))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(1), anyList()))
                .thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(1);
            return r;
        });

        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(1);
        dto.setAdherentId(1);

        ReservationResponseDTO result = reservationService.creerReservation(dto);
        assertNotNull(result);
        assertEquals(ReservationStatut.EN_ATTENTE, result.getStatut());
        assertEquals("Livre Indisponible", result.getLivreNom());
        assertEquals("Jean Dupont", result.getAdherentNom());
    }

    // ========== RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre ==========

    @Test
    void creerReservation_deuxiemeReservationMemeLivre_doitEchouer() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(1)).thenReturn(Optional.of(adherent));

        Reservation reservationExistante = new Reservation();
        reservationExistante.setLivre(livreIndisponible);
        reservationExistante.setStatut(ReservationStatut.EN_ATTENTE);

        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.EN_ATTENTE))
                .thenReturn(Collections.singletonList(reservationExistante));
        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.DISPONIBLE))
                .thenReturn(Collections.emptyList());

        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(1);
        dto.setAdherentId(1);

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.creerReservation(dto));
        assertTrue(exception.getMessage().contains("RG-02"));
    }

    // ========== RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées ==========

    @Test
    void creerReservation_troisiemeReservation_doitReussir() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(1)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.EN_ATTENTE))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.DISPONIBLE))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(1), anyList()))
                .thenReturn(2L); // 2 réservations actives déjà
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(3);
            return r;
        });

        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(1);
        dto.setAdherentId(1);

        ReservationResponseDTO result = reservationService.creerReservation(dto);
        assertNotNull(result);
        assertEquals(ReservationStatut.EN_ATTENTE, result.getStatut());
    }

    @Test
    void creerReservation_quatriemeReservation_doitEchouer() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(1)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.EN_ATTENTE))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.findByAdherentUserIdAndStatut(1, ReservationStatut.DISPONIBLE))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(eq(1), anyList()))
                .thenReturn(3L); // 3 réservations actives déjà

        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(1);
        dto.setAdherentId(1);

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.creerReservation(dto));
        assertTrue(exception.getMessage().contains("RG-03"));
    }

    // ========== RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE ==========

    @Test
    void annulerReservation_enAttente_doitReussir() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(ReservationStatut.EN_ATTENTE);
        reservation.setLivre(livreIndisponible);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(new Date());
        reservation.setDateExpiration(new Date());

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponseDTO result = reservationService.annulerReservation(1);
        assertEquals(ReservationStatut.ANNULEE, result.getStatut());
    }

    @Test
    void annulerReservation_disponible_doitReussir() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(ReservationStatut.DISPONIBLE);
        reservation.setLivre(livreIndisponible);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(new Date());
        reservation.setDateExpiration(new Date());

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponseDTO result = reservationService.annulerReservation(1);
        assertEquals(ReservationStatut.ANNULEE, result.getStatut());
    }

    // ========== RG-06 : Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état ==========

    @Test
    void annulerReservation_annulee_doitEchouer() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(ReservationStatut.ANNULEE);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.annulerReservation(1));
        assertTrue(exception.getMessage().contains("RG-06"));
    }

    @Test
    void annulerReservation_expiree_doitEchouer() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(ReservationStatut.EXPIREE);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.annulerReservation(1));
        assertTrue(exception.getMessage().contains("RG-06"));
    }

    @Test
    void annulerReservation_honoree_doitEchouer() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(ReservationStatut.HONOREE);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.annulerReservation(1));
        assertTrue(exception.getMessage().contains("RG-06"));
    }

    // ========== Validation DTO ==========

    @Test
    void creerReservation_sansLivreId_doitEchouer() {
        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setAdherentId(1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> reservationService.creerReservation(dto));
        assertTrue(exception.getMessage().contains("livreId"));
    }

    @Test
    void creerReservation_sansAdherentId_doitEchouer() {
        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> reservationService.creerReservation(dto));
        assertTrue(exception.getMessage().contains("adherentId"));
    }

    // ========== 404 Not Found ==========

    @Test
    void creerReservation_livreInexistant_doitEchouer() {
        when(booksRepository.findById(99)).thenReturn(Optional.empty());

        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(99);
        dto.setAdherentId(1);

        assertThrows(NotFoundException.class,
                () -> reservationService.creerReservation(dto));
    }

    @Test
    void creerReservation_adherentInexistant_doitEchouer() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(99)).thenReturn(Optional.empty());

        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(1);
        dto.setAdherentId(99);

        assertThrows(NotFoundException.class,
                () -> reservationService.creerReservation(dto));
    }

    // ========== Consultation et suppression ==========

    @Test
    void consulterReservation_existante_doitReussir() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setLivre(livreIndisponible);
        reservation.setAdherent(adherent);
        reservation.setStatut(ReservationStatut.EN_ATTENTE);
        reservation.setDateReservation(new Date());
        reservation.setDateExpiration(new Date());

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        ReservationResponseDTO result = reservationService.consulterReservation(1);
        assertNotNull(result);
        assertEquals(1, result.getId());
    }

    @Test
    void consulterReservation_inexistante_doitEchouer() {
        when(reservationRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> reservationService.consulterReservation(99));
    }

    @Test
    void supprimerReservation_doitReussir() {
        Reservation reservation = new Reservation();
        reservation.setId(1);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        assertDoesNotThrow(() -> reservationService.supprimerReservation(1));
        verify(reservationRepository, times(1)).delete(reservation);
    }
}
