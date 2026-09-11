package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationCreateDTO;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import lombok.var;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

    private Users adherent;
    private Books livreIndisponible;

    @BeforeEach
    void setUp() {
        Role roleUser = new Role();
        roleUser.setRoleId(2);
        roleUser.setRoleName("User");

        adherent = new Users();
        adherent.setUserId(10);
        adherent.setUsername("adherent-test");
        adherent.setRole(Set.of(roleUser));

        livreIndisponible = new Books();
        livreIndisponible.setBookId(5);
        livreIndisponible.setNoOfCopies(0);

        lenient().when(usersRepository.findByUsername("adherent-test")).thenReturn(Optional.of(adherent));

        var authentication = new UsernamePasswordAuthenticationToken(
                "adherent-test", null, List.of(new SimpleGrantedAuthority("ROLE_User")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unAdherentAvecDeuxReservationsActivesPeutEnCreerUneTroisieme() {
        when(booksRepository.findById(5)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherent_UserIdAndLivre_BookIdAndStatutIn(eq(10), eq(5), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.findByAdherent_UserIdAndStatutIn(eq(10), anyList()))
                .thenReturn(List.of(new Reservation(), new Reservation()));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationCreateDTO dto = new ReservationCreateDTO();
        dto.setLivreId(5);

        assertThat(reservationService.creer(dto)).isNotNull();
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void unAdherentAvecTroisReservationsActivesRecoitUnRefus() {
        when(booksRepository.findById(5)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(10)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherent_UserIdAndLivre_BookIdAndStatutIn(eq(10), eq(5), anyList()))
                .thenReturn(Collections.emptyList());
        when(reservationRepository.findByAdherent_UserIdAndStatutIn(eq(10), anyList()))
                .thenReturn(List.of(new Reservation(), new Reservation(), new Reservation()));

        ReservationCreateDTO dto = new ReservationCreateDTO();
        dto.setLivreId(5);

        assertThatThrownBy(() -> reservationService.creer(dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("RG-03");

        verify(reservationRepository, never()).save(any(Reservation.class));
    }
}