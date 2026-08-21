package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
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

    @BeforeEach
    void setUp() {
        Books livre = new Books();
        livre.setBookId(1);
        livre.setBookName("Le Petit Prince");
        livre.setNoOfCopies(0);

        Users adherent = new Users();
        adherent.setUserId(1);
        adherent.setName("Marcel");

        when(booksRepository.findById(1)).thenReturn(Optional.of(livre));
        when(usersRepository.findById(1)).thenReturn(Optional.of(adherent));
        when(reservationRepository.existsByLivreAndAdherentAndStatutIn(any(), any(), anyCollection()))
                .thenReturn(false);
    }

    @Test
    void rg03_refuseLaQuatriemeReservationActive() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(1);

        when(reservationRepository.countByAdherentAndStatutIn(any(), anyCollection()))
                .thenReturn(3L);

        assertThatThrownBy(() -> reservationService.creerReservation(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("RG-03");
    }
}
