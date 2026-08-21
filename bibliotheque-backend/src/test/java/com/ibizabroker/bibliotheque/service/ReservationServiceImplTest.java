package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.dto.ReservationResponseDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Statut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.exceptions.ReservationConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private BooksRepository booksRepository;
    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    private Books livreIndisponible;
    private Books livreDisponible;
    private Users adherent;

    @BeforeEach
    void setUp() {
        livreIndisponible = new Books();
        livreIndisponible.setBookId(1);
        livreIndisponible.setBookName("Le Petit Prince");
        livreIndisponible.setNoOfCopies(0);

        livreDisponible = new Books();
        livreDisponible.setBookId(2);
        livreDisponible.setBookName("1984");
        livreDisponible.setNoOfCopies(3);

        adherent = new Users();
        adherent.setUserId(10);
        adherent.setUsername("jdupont");
    }

    private ReservationRequestDTO requestFor(Integer livreId, Integer adherentId) {
        ReservationRequestDTO dto = new ReservationRequestDTO();
        dto.setLivreId(livreId);
        dto.setAdherentId(adherentId);
        return dto;
    }

    private Reservation reservationWithStatut(Statut statut) {
        Reservation r = new Reservation();
        r.setId(50);
        r.setLivreId(1);
        r.setAdherentId(10);
        r.setDateReservation(LocalDateTime.now().minusDays(1));
        r.setDateExpiration(LocalDateTime.now().plusDays(6));
        r.setStatut(statut);
        return r;
    }

    // ---- create() : RG-01, RG-02, RG-03, RG-04 ----

    @Test
    void create_succeed_whenBookUnavailable() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.existsByLivreIdAndAdherentIdAndStatutIn(eq(1), eq(10), anyList())).thenReturn(false);
        when(reservationRepository.countByAdherentIdAndStatutIn(eq(10), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(100);
            return r;
        });

        ReservationResponseDTO result = reservationService.create(requestFor(1, 10));

        assertThat(result.getId()).isEqualTo(100);
        assertThat(result.getStatut()).isEqualTo(Statut.EN_ATTENTE);
        assertThat(result.getLivreId()).isEqualTo(1);
        assertThat(result.getAdherentId()).isEqualTo(10);
    }

    @Test
    void create_throwConflict_whenBookAvailable() {
        when(booksRepository.findById(2)).thenReturn(Optional.of(livreDisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));

        assertThatThrownBy(() -> reservationService.create(requestFor(2, 10)))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("disponible");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void create_throwNotFound_whenLivreIdUnknown() {
        when(booksRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(requestFor(999, 10)))
                .isInstanceOf(NotFoundException.class);

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void create_throwNotFound_whenAdherentIdUnknown() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(requestFor(1, 999)))
                .isInstanceOf(NotFoundException.class);

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void create_throwConflict_whenActiveReservationAlreadyExists_sameBookSameAdherent() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.existsByLivreIdAndAdherentIdAndStatutIn(eq(1), eq(10), anyList())).thenReturn(true);

        assertThatThrownBy(() -> reservationService.create(requestFor(1, 10)))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("réservation active");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void create_throwConflict_whenAdherentHas3ActiveReservations() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.existsByLivreIdAndAdherentIdAndStatutIn(eq(1), eq(10), anyList())).thenReturn(false);
        when(reservationRepository.countByAdherentIdAndStatutIn(eq(10), anyList())).thenReturn(3L);

        assertThatThrownBy(() -> reservationService.create(requestFor(1, 10)))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("3 réservations actives");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void create_dateExpiration_equalsDateReservationPlus7Days() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.existsByLivreIdAndAdherentIdAndStatutIn(eq(1), eq(10), anyList())).thenReturn(false);
        when(reservationRepository.countByAdherentIdAndStatutIn(eq(10), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationResponseDTO result = reservationService.create(requestFor(1, 10));

        assertThat(result.getDateReservation()).isNotNull();
        assertThat(result.getDateExpiration()).isEqualTo(result.getDateReservation().plusDays(7));
    }

    @Test
    void create_generatesDatesServerSide_ignoringAnyClientInput() {
        when(booksRepository.findById(1)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.existsByLivreIdAndAdherentIdAndStatutIn(eq(1), eq(10), anyList())).thenReturn(false);
        when(reservationRepository.countByAdherentIdAndStatutIn(eq(10), anyList())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDateTime before = LocalDateTime.now();
        ReservationResponseDTO result = reservationService.create(requestFor(1, 10));
        LocalDateTime after = LocalDateTime.now();

        assertThat(result.getDateReservation())
                .isBetween(before.minus(1, ChronoUnit.SECONDS), after.plus(1, ChronoUnit.SECONDS));
    }

    // ---- annuler() : RG-05, RG-06 ----

    @Test
    void annuler_succeed_whenStatutEnAttente() {
        Reservation r = reservationWithStatut(Statut.EN_ATTENTE);
        when(reservationRepository.findById(50)).thenReturn(Optional.of(r));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationResponseDTO result = reservationService.annuler(50);

        assertThat(result.getStatut()).isEqualTo(Statut.ANNULEE);
    }

    @Test
    void annuler_succeed_whenStatutDisponible() {
        Reservation r = reservationWithStatut(Statut.DISPONIBLE);
        when(reservationRepository.findById(50)).thenReturn(Optional.of(r));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationResponseDTO result = reservationService.annuler(50);

        assertThat(result.getStatut()).isEqualTo(Statut.ANNULEE);
    }

    @Test
    void annuler_throwConflict_whenStatutAnnulee() {
        Reservation r = reservationWithStatut(Statut.ANNULEE);
        when(reservationRepository.findById(50)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> reservationService.annuler(50))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("statut actuel: ANNULEE");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void annuler_throwConflict_whenStatutExpiree() {
        Reservation r = reservationWithStatut(Statut.EXPIREE);
        when(reservationRepository.findById(50)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> reservationService.annuler(50))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("statut actuel: EXPIREE");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void annuler_throwConflict_whenStatutHonoree() {
        Reservation r = reservationWithStatut(Statut.HONOREE);
        when(reservationRepository.findById(50)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> reservationService.annuler(50))
                .isInstanceOf(ReservationConflictException.class)
                .hasMessageContaining("statut actuel: HONOREE");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void annuler_throwNotFound_whenIdUnknown() {
        when(reservationRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.annuler(999))
                .isInstanceOf(NotFoundException.class);
    }

    // ---- findById / delete / findAll ----

    @Test
    void findById_throwNotFound_whenIdUnknown() {
        when(reservationRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.findById(999))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void findById_succeed_whenFound() {
        Reservation r = reservationWithStatut(Statut.EN_ATTENTE);
        when(reservationRepository.findById(50)).thenReturn(Optional.of(r));

        ReservationResponseDTO result = reservationService.findById(50);

        assertThat(result.getId()).isEqualTo(50);
    }

    @Test
    void delete_throwNotFound_whenIdUnknown() {
        when(reservationRepository.existsById(999)).thenReturn(false);

        assertThatThrownBy(() -> reservationService.delete(999))
                .isInstanceOf(NotFoundException.class);

        verify(reservationRepository, never()).deleteById(any());
    }

    @Test
    void delete_succeed_whenIdExists() {
        when(reservationRepository.existsById(50)).thenReturn(true);

        reservationService.delete(50);

        verify(reservationRepository).deleteById(50);
    }

    @Test
    void findAll_filtersByStatutAndAdherentId() {
        Reservation r = reservationWithStatut(Statut.EN_ATTENTE);
        when(reservationRepository.findByAdherentIdAndStatut(10, Statut.EN_ATTENTE)).thenReturn(List.of(r));

        List<ReservationResponseDTO> result = reservationService.findAll(Statut.EN_ATTENTE, 10);

        assertThat(result).hasSize(1);
        verify(reservationRepository).findByAdherentIdAndStatut(10, Statut.EN_ATTENTE);
    }

    @Test
    void findAll_withoutFilters_returnsAll() {
        Reservation r = reservationWithStatut(Statut.EN_ATTENTE);
        when(reservationRepository.findAll()).thenReturn(List.of(r));

        List<ReservationResponseDTO> result = reservationService.findAll(null, null);

        assertThat(result).hasSize(1);
    }
}
