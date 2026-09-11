package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequestDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.enums.StatusReservation;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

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
    private Users adherent;

    @BeforeEach
    void setUp() {
        livreIndisponible = new Books();
        livreIndisponible.setBookId(5);
        livreIndisponible.setBookName("Le Petit Prince");
        livreIndisponible.setNoOfCopies(0);

        adherent = new Users();
        adherent.setUserId(3);
        adherent.setUsername("daphane");
    }

    @Test
    void creerReservation_refuseLaQuatriemeReservationActive() {
        when(booksRepository.findById(5)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findByUsername("daphane")).thenReturn(Optional.of(adherent));
        when(usersRepository.findById(3)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentIdAndLivreIdAndStatutIn(anyInt(), anyInt(), anyList()))
                .thenReturn(List.of());
        when(reservationRepository.findByAdherentIdAndStatutIn(anyInt(), anyList()))
                .thenReturn(List.of(new Reservation(), new Reservation(), new Reservation()));

        ReservationRequestDTO requestDTO = new ReservationRequestDTO();
        requestDTO.setLivreId(5);
        requestDTO.setAdherentId(3);

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> reservationService.creerReservation(requestDTO, "daphane", false));

        assertTrue(exception.getMessage().contains("RG-03"));
    }

    @Test
    void creerReservation_accepteLaTroisiemeReservationActive() {
        when(booksRepository.findById(5)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findByUsername("daphane")).thenReturn(Optional.of(adherent));
        when(usersRepository.findById(3)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentIdAndLivreIdAndStatutIn(anyInt(), anyInt(), anyList()))
                .thenReturn(List.of());
        when(reservationRepository.findByAdherentIdAndStatutIn(anyInt(), anyList()))
                .thenReturn(List.of(new Reservation(), new Reservation()));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationRequestDTO requestDTO = new ReservationRequestDTO();
        requestDTO.setLivreId(5);
        requestDTO.setAdherentId(3);

        assertEquals(StatusReservation.EN_ATTENTE,
                reservationService.creerReservation(requestDTO, "daphane", false).getStatut());
    }
}
