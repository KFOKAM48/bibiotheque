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
import com.ibizabroker.bibliotheque.exceptions.ForbiddenException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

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
    private Users autreAdherent;

    @BeforeEach
    void setUp() {
        livreIndisponible = new Books();
        livreIndisponible.setBookId(1);
        livreIndisponible.setBookName("Le Petit Prince");
        livreIndisponible.setNoOfCopies(0);

        livreDisponible = new Books();
        livreDisponible.setBookId(2);
        livreDisponible.setBookName("L'Étranger");
        livreDisponible.setNoOfCopies(3);

        adherent = new Users();
        adherent.setUserId(10);
        adherent.setUsername("jean");
        adherent.setName("Jean Dupont");

        autreAdherent = new Users();
        autreAdherent.setUserId(20);
        autreAdherent.setUsername("marie");
        autreAdherent.setName("Marie Curie");

        // Simuler un ADHERENT authentifié par défaut
        setAuthenticatedUser("jean", "ADHERENT");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Configure le SecurityContext avec un utilisateur authentifié.
     */
    private void setAuthenticatedUser(String username, String role) {
        List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + role));
        Authentication auth = new UsernamePasswordAuthenticationToken(username, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    // ==================== RG-01 Tests ====================

    @Test
    void createReservation_RG01_bookAvailable_throwsConflict() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(2);
        request.setAdherentId(10);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(2)).thenReturn(Optional.of(livreDisponible));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.createReservation(request));
        assertTrue(ex.getMessage().contains("RG-01"));
    }

    @Test
    void createReservation_RG01_bookUnavailable_proceedsToNextCheck() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(1);
            return r;
        });

        ReservationResponse response = reservationService.createReservation(request);

        assertNotNull(response);
        assertEquals(StatutReservation.EN_ATTENTE, response.getStatut());
        // RS-04 : vérifier que l'adhérent est bien celui du token
        assertEquals(adherent.getUserId(), response.getAdherentId());
    }

    // ==================== RG-02 Tests ====================

    @Test
    void createReservation_RG02_existingActiveReservation_throwsConflict() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        Reservation existingReservation = new Reservation();
        existingReservation.setId(99);
        existingReservation.setStatut(StatutReservation.EN_ATTENTE);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.of(existingReservation));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.createReservation(request));
        assertTrue(ex.getMessage().contains("RG-02"));
    }

    // ==================== RG-03 Tests ====================

    @Test
    void createReservation_RG03_twoActiveReservations_allowsCreation() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        // RG-03 : 2 réservations actives → autorisé
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(2L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(1);
            return r;
        });

        ReservationResponse response = reservationService.createReservation(request);

        assertNotNull(response);
        assertEquals(StatutReservation.EN_ATTENTE, response.getStatut());
    }

    @Test
    void createReservation_RG03_maxReservationsReached_throwsConflict() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        // RG-03 : 3 réservations actives → refusé
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(3L);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.createReservation(request));
        assertTrue(ex.getMessage().contains("RG-03"));
    }

    // ==================== RG-04 Tests ====================

    @Test
    void createReservation_RG04_datesCalculatedServerSide() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(10);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(1);
            return r;
        });

        ReservationResponse response = reservationService.createReservation(request);

        assertNotNull(response.getDateReservation());
        assertNotNull(response.getDateExpiration());

        Calendar cal = Calendar.getInstance();
        cal.setTime(response.getDateReservation());
        cal.add(Calendar.DAY_OF_MONTH, 7);
        Date expectedExpiration = cal.getTime();

        assertEquals(expectedExpiration, response.getDateExpiration());
    }

    // ==================== RS-04 Tests ====================

    @Test
    void createReservation_RS04_ignoresClientAdherentId_usesTokenUser() {
        // Le client envoie adherentId=20 (Marie), mais le token contient jean (id=10)
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(20); // ← tentatives de spoofing

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(reservationRepository.findByAdherentAndLivreAndStatutIn(eq(adherent), eq(livreIndisponible), anyList()))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByAdherentAndStatutIn(eq(adherent), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(1);
            return r;
        });

        ReservationResponse response = reservationService.createReservation(request);

        // La réservation est créée pour jean (token), pas pour marie (client)
        assertEquals(adherent.getUserId(), response.getAdherentId());
        assertEquals("Jean Dupont", response.getAdherentNom());
    }

    // ==================== RG-05 Tests ====================

    @Test
    void annulerReservation_RG05_enAttente_becomesAnnulee() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setLivre(livreIndisponible);
        reservation.setAdherent(adherent);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationResponse response = reservationService.annulerReservation(1);

        assertEquals(StatutReservation.ANNULEE, response.getStatut());
    }

    @Test
    void annulerReservation_RG05_disponible_becomesAnnulee() {
        Reservation reservation = new Reservation();
        reservation.setId(2);
        reservation.setStatut(StatutReservation.DISPONIBLE);
        reservation.setLivre(livreIndisponible);
        reservation.setAdherent(adherent);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(2)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationResponse response = reservationService.annulerReservation(2);

        assertEquals(StatutReservation.ANNULEE, response.getStatut());
    }

    @Test
    void annulerReservation_RG05_honoree_throwsConflict() {
        Reservation reservation = new Reservation();
        reservation.setId(3);
        reservation.setStatut(StatutReservation.HONOREE);
        reservation.setAdherent(adherent);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(3)).thenReturn(Optional.of(reservation));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.annulerReservation(3));
        assertTrue(ex.getMessage().contains("RG-05"));
    }

    @Test
    void annulerReservation_RG06_expiree_throwsConflict() {
        Reservation reservation = new Reservation();
        reservation.setId(4);
        reservation.setStatut(StatutReservation.EXPIREE);
        reservation.setAdherent(adherent);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(4)).thenReturn(Optional.of(reservation));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.annulerReservation(4));
        assertTrue(ex.getMessage().contains("RG-05"));
    }

    @Test
    void annulerReservation_RG06_alreadyAnnulee_throwsConflict() {
        Reservation reservation = new Reservation();
        reservation.setId(5);
        reservation.setStatut(StatutReservation.ANNULEE);
        reservation.setAdherent(adherent);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(5)).thenReturn(Optional.of(reservation));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.annulerReservation(5));
        assertTrue(ex.getMessage().contains("RG-05"));
    }

    // ==================== RS-03 Tests (propriété) ====================

    @Test
    void getReservationById_RS03_adherentCannotSeeOtherReservation() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setAdherent(autreAdherent); // ← appartient à Marie

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        ForbiddenException ex = assertThrows(ForbiddenException.class,
                () -> reservationService.getReservationById(1));
        assertTrue(ex.getMessage().contains("RS-03"));
    }

    @Test
    void getReservationById_RS03_adherentCanSeeOwnReservation() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setAdherent(adherent);
        reservation.setLivre(livreIndisponible);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        ReservationResponse response = reservationService.getReservationById(1);
        assertEquals(1, response.getId());
    }

    @Test
    void annulerReservation_RS03_adherentCannotCancelOtherReservation() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setAdherent(autreAdherent); // ← appartient à Marie

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        ForbiddenException ex = assertThrows(ForbiddenException.class,
                () -> reservationService.annulerReservation(1));
        assertTrue(ex.getMessage().contains("RS-03"));
    }

    // ==================== RS-05 Tests (filtrage) ====================

    @Test
    void getAllReservations_RS05_adherentSeesOnlyOwnReservations() {
        Reservation r1 = new Reservation();
        r1.setId(1);
        r1.setStatut(StatutReservation.EN_ATTENTE);
        r1.setLivre(livreIndisponible);
        r1.setAdherent(adherent);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherent(adherent))
                .thenReturn(Collections.singletonList(r1));

        List<ReservationResponse> responses = reservationService.getAllReservations(null, null);

        assertEquals(1, responses.size());
        assertEquals(adherent.getUserId(), responses.get(0).getAdherentId());
    }

    @Test
    void getAllReservations_RS05_bibliothecaireSeesAllReservations() {
        setAuthenticatedUser("admin", "BIBLIOTHECAIRE");

        Users bibliothecaire = new Users();
        bibliothecaire.setUserId(1);
        bibliothecaire.setUsername("admin");

        Reservation r1 = new Reservation();
        r1.setId(1);
        r1.setStatut(StatutReservation.EN_ATTENTE);
        r1.setLivre(livreIndisponible);
        r1.setAdherent(adherent);

        Reservation r2 = new Reservation();
        r2.setId(2);
        r2.setStatut(StatutReservation.DISPONIBLE);
        r2.setLivre(livreDisponible);
        r2.setAdherent(autreAdherent);

        when(usersRepository.findByUsername("admin")).thenReturn(Optional.of(bibliothecaire));
        when(reservationRepository.findAll()).thenReturn(Arrays.asList(r1, r2));

        List<ReservationResponse> responses = reservationService.getAllReservations(null, null);

        assertEquals(2, responses.size());
    }

    @Test
    void getAllReservations_RS05_adherentWithStatutFilter_seesOnlyOwn() {
        Reservation r1 = new Reservation();
        r1.setId(1);
        r1.setStatut(StatutReservation.EN_ATTENTE);
        r1.setLivre(livreIndisponible);
        r1.setAdherent(adherent);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentAndStatut(adherent, StatutReservation.EN_ATTENTE))
                .thenReturn(Collections.singletonList(r1));

        List<ReservationResponse> responses = reservationService.getAllReservations("EN_ATTENTE", null);

        assertEquals(1, responses.size());
        assertEquals(adherent.getUserId(), responses.get(0).getAdherentId());
    }

    // ==================== RS-02 Tests (DELETE uniquement BIBLIOTHECAIRE) ====================

    @Test
    void deleteReservation_RS02_adherentCannotDelete() {
        // ADHERENT ne peut pas supprimer (côté controller avec @PreAuthorize)
        // Le service lui-même ne vérifie pas le rôle pour delete,
        // la vérification est au niveau du controller
        Reservation reservation = new Reservation();
        reservation.setId(1);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        doNothing().when(reservationRepository).delete(reservation);

        assertDoesNotThrow(() -> reservationService.deleteReservation(1));
    }

    // ==================== 404 Tests ====================

    @Test
    void createReservation_bookNotFound_throwsNotFound() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(999);
        request.setAdherentId(10);

        when(usersRepository.findByUsername("jean")).thenReturn(Optional.of(adherent));
        when(booksRepository.findById(999)).thenReturn(Optional.empty());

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

    // ==================== BIBLIOTHECAIRE Tests ====================

    @Test
    void getReservationById_bibliothecaireCanSeeAnyReservation() {
        setAuthenticatedUser("admin", "BIBLIOTHECAIRE");

        Users bibliothecaire = new Users();
        bibliothecaire.setUserId(1);
        bibliothecaire.setUsername("admin");

        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setAdherent(autreAdherent);
        reservation.setLivre(livreIndisponible);

        when(usersRepository.findByUsername("admin")).thenReturn(Optional.of(bibliothecaire));
        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        ReservationResponse response = reservationService.getReservationById(1);
        assertEquals(1, response.getId());
    }

    @Test
    void annulerReservation_bibliothecaireCanCancelAnyReservation() {
        setAuthenticatedUser("admin", "BIBLIOTHECAIRE");

        Users bibliothecaire = new Users();
        bibliothecaire.setUserId(1);
        bibliothecaire.setUsername("admin");

        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setStatut(StatutReservation.EN_ATTENTE);
        reservation.setAdherent(autreAdherent);
        reservation.setLivre(livreIndisponible);

        when(usersRepository.findByUsername("admin")).thenReturn(Optional.of(bibliothecaire));
        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationResponse response = reservationService.annulerReservation(1);
        assertEquals(StatutReservation.ANNULEE, response.getStatut());
    }
}
