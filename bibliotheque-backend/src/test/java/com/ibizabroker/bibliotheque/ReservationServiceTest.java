package com.ibizabroker.bibliotheque;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Test unitaire pour RG-03 : un adhérent ne peut pas dépasser 3 réservations actives simultanées.
 */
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

    private Books creerLivreIndisponible(Integer bookId) {
        Books livre = new Books();
        livre.setBookId(bookId);
        livre.setBookName("Livre Test");
        livre.setNoOfCopies(0); // indisponible
        return livre;
    }

    private Users creerAdherent(Integer userId) {
        Users user = new Users();
        user.setUserId(userId);
        user.setName("Adhérent Test");
        return user;
    }

    private ReservationRequest creerRequest(Integer livreId, Integer adherentId) {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(livreId);
        request.setAdherentId(adherentId);
        return request;
    }

    @Test
    void rg03_adherent_avec_trois_reservations_actives_recoit_un_refus() {
        // Arrange : l'adhérent a déjà 3 réservations actives
        Integer adherentId = 1;
        Integer livreId = 10;

        when(booksRepository.findById(livreId)).thenReturn(Optional.of(creerLivreIndisponible(livreId)));
        when(usersRepository.findById(adherentId)).thenReturn(Optional.of(creerAdherent(adherentId)));

        // RG-01 passe : livre indisponible (noOfCopies == 0)
        // RG-02 passe : aucune réservation active pour ce livre/l'adhérent
        when(reservationRepository.countByAdherentUserIdAndLivreBookIdAndStatutIn(
                eq(adherentId), eq(livreId), anyList())).thenReturn(0L);

        // RG-03 : 3 réservations actives déjà existantes
        when(reservationRepository.countByAdherentUserIdAndStatutIn(
                eq(adherentId), anyList())).thenReturn(3L);

        ReservationRequest request = creerRequest(livreId, adherentId);

        // Act & Assert : doit lever ConflictException avec message RG-03
        ConflictException exception = assertThrows(ConflictException.class,
                () -> reservationService.creer(request));

        assertTrue(exception.getMessage().contains("RG-03"),
                "Le message d'erreur doit mentionner RG-03");
        assertTrue(exception.getMessage().contains("3 réservations actives"),
                "Le message doit mentionner la limite de 3 réservations actives");

        // Vérifier qu'aucune sauvegarde n'a été effectuée
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void rg03_adherent_avec_deux_reservations_actives_peut_creer_une_troisieme() {
        // Arrange : l'adhérent a 2 réservations actives (doit être autorisé)
        Integer adherentId = 1;
        Integer livreId = 10;

        when(booksRepository.findById(livreId)).thenReturn(Optional.of(creerLivreIndisponible(livreId)));
        when(usersRepository.findById(adherentId)).thenReturn(Optional.of(creerAdherent(adherentId)));

        when(reservationRepository.countByAdherentUserIdAndLivreBookIdAndStatutIn(
                eq(adherentId), eq(livreId), anyList())).thenReturn(0L);
        when(reservationRepository.countByAdherentUserIdAndStatutIn(
                eq(adherentId), anyList())).thenReturn(2L);

        ReservationRequest request = creerRequest(livreId, adherentId);

        // Le mock de save doit retourner une réservation valide
        Reservation reservationSauvegardee = new Reservation();
        reservationSauvegardee.setReservationId(1);
        reservationSauvegardee.setLivre(creerLivreIndisponible(livreId));
        reservationSauvegardee.setAdherent(creerAdherent(adherentId));
        reservationSauvegardee.setStatut(ReservationStatut.EN_ATTENTE);
        when(reservationRepository.save(any())).thenReturn(reservationSauvegardee);

        // Act : doit réussir
        assertDoesNotThrow(() -> reservationService.creer(request));

        // Vérifier que save a bien été appelé
        verify(reservationRepository, times(1)).save(any());
    }

    @Test
    void rg02_devrait_refuser_une_deuxieme_reservation_active_pour_le_meme_livre() {
        Integer adherentId = 1;
        Integer livreId = 10;

        when(booksRepository.findById(livreId)).thenReturn(Optional.of(creerLivreIndisponible(livreId)));
        when(usersRepository.findById(adherentId)).thenReturn(Optional.of(creerAdherent(adherentId)));

        // RG-02 : une réservation active existe déjà pour ce livre/adhérent
        when(reservationRepository.countByAdherentUserIdAndLivreBookIdAndStatutIn(
                eq(adherentId), eq(livreId), anyList())).thenReturn(1L);

        ReservationRequest request = creerRequest(livreId, adherentId);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> reservationService.creer(request));

        assertTrue(exception.getMessage().contains("RG-02"),
                "Le message d'erreur doit mentionner RG-02");
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void rg01_devrait_refuser_la_reservation_dun_livre_disponible() {
        Integer adherentId = 1;
        Integer livreId = 10;

        Books livre = creerLivreIndisponible(livreId);
        livre.setNoOfCopies(2); // disponible !

        when(booksRepository.findById(livreId)).thenReturn(Optional.of(livre));
        when(usersRepository.findById(adherentId)).thenReturn(Optional.of(creerAdherent(adherentId)));

        ReservationRequest request = creerRequest(livreId, adherentId);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> reservationService.creer(request));

        assertTrue(exception.getMessage().contains("RG-01"),
                "Le message d'erreur doit mentionner RG-01");
        verify(reservationRepository, never()).save(any());
    }
}
