package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link ReservationService}, depots mockes.
 *
 * <p>Complementaires de {@code ReservationServiceTest}, qui joue les memes regles
 * sur une vraie base H2. L'interet de cette variante :
 * <ul>
 *   <li>elle isole la logique metier de la persistance — un echec ici designe le
 *       service, jamais le mapping JPA ni le jeu de donnees ;</li>
 *   <li>elle permet de verifier ce qu'une assertion sur l'etat final ne montre
 *       pas : qu'aucune ecriture n'a lieu quand une regle est violee, et dans quel
 *       ordre les controles s'enchainent ;</li>
 *   <li>elle tourne sans contexte Spring, donc en quelques millisecondes.</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ReservationService (unitaire, depots mockes)")
class ReservationServiceUnitTest {

    private static final int LIVRE_ID = 42;
    private static final int ADHERENT_ID = 7;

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
    void preparer() {
        livreIndisponible = livre(LIVRE_ID, "L2 - L'Etranger", 0);
        adherent = adherent(ADHERENT_ID, "Adherent A1");
    }

    // ---------------------------------------------------------------- outils

    private static Books livre(int id, String nom, Integer exemplaires) {
        Books livre = new Books();
        livre.setBookId(id);
        livre.setBookName(nom);
        livre.setNoOfCopies(exemplaires);
        return livre;
    }

    private static Users adherent(int id, String nom) {
        Users adherent = new Users();
        adherent.setUserId(id);
        adherent.setName(nom);
        return adherent;
    }

    private static ReservationRequest demande(Integer livreId, Integer adherentId) {
        ReservationRequest demande = new ReservationRequest();
        demande.setLivreId(livreId);
        demande.setAdherentId(adherentId);
        return demande;
    }

    /** Le save des depots Spring Data renvoie l'entite : on le reproduit. */
    private void renvoyerLEntiteSauvegardee() {
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    /** Chemin nominal : le livre et l'adherent existent, aucune reservation active. */
    private void chemminNominal() {
        when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.of(livreIndisponible));
        when(usersRepository.findById(ADHERENT_ID)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserId(ADHERENT_ID)).thenReturn(List.of());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(anyInt(), anyList())).thenReturn(0L);
    }

    // ------------------------------------------------------------ validation

    @Nested
    @DisplayName("Validation des champs obligatoires")
    class Validation {

        @Test
        @DisplayName("livreId manquant : IllegalArgumentException, aucun acces aux depots")
        void livreIdManquant() {
            assertThatThrownBy(() -> reservationService.createReservation(demande(null, ADHERENT_ID)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("livreId");

            verify(booksRepository, never()).findById(anyInt());
            verify(reservationRepository, never()).save(any());
        }

        @Test
        @DisplayName("adherentId manquant : IllegalArgumentException avant toute lecture")
        void adherentIdManquant() {
            assertThatThrownBy(() -> reservationService.createReservation(demande(LIVRE_ID, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("adherentId");

            verify(booksRepository, never()).findById(anyInt());
        }

        @Test
        @DisplayName("Demande nulle : IllegalArgumentException, pas de NullPointerException")
        void demandeNulle() {
            assertThatThrownBy(() -> reservationService.createReservation(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ----------------------------------------------------- existence / 404

    @Nested
    @DisplayName("Entites introuvables")
    class Introuvables {

        @Test
        @DisplayName("Livre inconnu : NotFoundException, l'adherent n'est meme pas lu")
        void livreInconnu() {
            when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID)))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining(String.valueOf(LIVRE_ID));

            verify(usersRepository, never()).findById(anyInt());
        }

        @Test
        @DisplayName("Adherent inconnu : NotFoundException, aucune ecriture")
        void adherentInconnu() {
            when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.of(livreIndisponible));
            when(usersRepository.findById(ADHERENT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID)))
                    .isInstanceOf(NotFoundException.class);

            verify(reservationRepository, never()).save(any());
        }
    }

    // ------------------------------------------------------ regles RG-01..04

    @Nested
    @DisplayName("Regles de gestion")
    class Regles {

        @Test
        @DisplayName("RG-01 : un livre en stock n'est pas reservable et rien n'est ecrit")
        void rg01() {
            when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.of(livre(LIVRE_ID, "L1", 3)));
            when(usersRepository.findById(ADHERENT_ID)).thenReturn(Optional.of(adherent));

            assertThatThrownBy(() -> reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-01");

            verify(reservationRepository, never()).save(any());
        }

        /**
         * {@code noOfCopies} est un {@code Integer} nullable et le service teste
         * {@code != null && > 0} : un livre sans stock renseigne passe RG-01. Le
         * test fige ce choix, qui est aussi celui que ferait un livre cree par
         * {@code POST /admin/books} avec un corps incomplet.
         */
        @Test
        @DisplayName("RG-01 : un stock null est traite comme indisponible, donc reservable")
        void rg01AvecStockNull() {
            Books sansStock = livre(LIVRE_ID, "Livre sans stock renseigne", null);
            when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.of(sansStock));
            when(usersRepository.findById(ADHERENT_ID)).thenReturn(Optional.of(adherent));
            when(reservationRepository.findByAdherentUserId(ADHERENT_ID)).thenReturn(List.of());
            when(reservationRepository.countByAdherentUserIdAndStatutIn(anyInt(), anyList())).thenReturn(0L);
            renvoyerLEntiteSauvegardee();

            assertThat(reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID)))
                    .extracting(ReservationResponse::getStatut)
                    .isEqualTo(ReservationStatut.EN_ATTENTE);
        }

        @Test
        @DisplayName("RG-02 : une reservation active sur le meme livre bloque la seconde")
        void rg02() {
            Reservation existante = new Reservation();
            existante.setLivre(livreIndisponible);
            existante.setAdherent(adherent);
            existante.setStatut(ReservationStatut.EN_ATTENTE);

            when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.of(livreIndisponible));
            when(usersRepository.findById(ADHERENT_ID)).thenReturn(Optional.of(adherent));
            when(reservationRepository.findByAdherentUserId(ADHERENT_ID)).thenReturn(List.of(existante));

            assertThatThrownBy(() -> reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-02");
        }

        @Test
        @DisplayName("RG-02 : une reservation ANNULEE sur le meme livre ne bloque pas")
        void rg02IgnoreLesStatutsTermines() {
            Reservation annulee = new Reservation();
            annulee.setLivre(livreIndisponible);
            annulee.setAdherent(adherent);
            annulee.setStatut(ReservationStatut.ANNULEE);

            when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.of(livreIndisponible));
            when(usersRepository.findById(ADHERENT_ID)).thenReturn(Optional.of(adherent));
            when(reservationRepository.findByAdherentUserId(ADHERENT_ID)).thenReturn(List.of(annulee));
            when(reservationRepository.countByAdherentUserIdAndStatutIn(anyInt(), anyList())).thenReturn(0L);
            renvoyerLEntiteSauvegardee();

            assertThat(reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID))).isNotNull();
        }

        @Test
        @DisplayName("RG-03 : la limite est atteinte des trois reservations actives")
        void rg03() {
            when(booksRepository.findById(LIVRE_ID)).thenReturn(Optional.of(livreIndisponible));
            when(usersRepository.findById(ADHERENT_ID)).thenReturn(Optional.of(adherent));
            when(reservationRepository.findByAdherentUserId(ADHERENT_ID)).thenReturn(List.of());
            when(reservationRepository.countByAdherentUserIdAndStatutIn(anyInt(), anyList())).thenReturn(3L);

            assertThatThrownBy(() -> reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-03");

            verify(reservationRepository, never()).save(any());
        }

        @Test
        @DisplayName("RG-03 : deux reservations actives laissent passer la troisieme")
        void rg03SousLaLimite() {
            chemminNominal();
            when(reservationRepository.countByAdherentUserIdAndStatutIn(anyInt(), anyList())).thenReturn(2L);
            renvoyerLEntiteSauvegardee();

            assertThat(reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID))).isNotNull();
        }

        @Test
        @DisplayName("RG-04 : l'entite sauvegardee porte une expiration a J+7 et le statut EN_ATTENTE")
        void rg04() {
            chemminNominal();
            renvoyerLEntiteSauvegardee();

            reservationService.createReservation(demande(LIVRE_ID, ADHERENT_ID));

            ArgumentCaptor<Reservation> capture = ArgumentCaptor.forClass(Reservation.class);
            verify(reservationRepository).save(capture.capture());
            Reservation sauvegardee = capture.getValue();

            assertThat(sauvegardee.getStatut()).isEqualTo(ReservationStatut.EN_ATTENTE);
            assertThat(Duration.between(
                    sauvegardee.getDateReservation().toInstant(),
                    sauvegardee.getDateExpiration().toInstant()))
                    .isCloseTo(Duration.ofDays(7), Duration.ofSeconds(10));
        }
    }

    // ----------------------------------------------------- annulation RG-05/06

    @Nested
    @DisplayName("Annulation")
    class Annulation {

        private Reservation reservation(ReservationStatut statut) {
            Reservation reservation = new Reservation();
            reservation.setReservationId(1);
            reservation.setLivre(livreIndisponible);
            reservation.setAdherent(adherent);
            reservation.setStatut(statut);
            reservation.setDateReservation(new java.util.Date());
            reservation.setDateExpiration(new java.util.Date());
            return reservation;
        }

        @Test
        @DisplayName("EN_ATTENTE devient ANNULEE")
        void depuisEnAttente() {
            when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation(ReservationStatut.EN_ATTENTE)));
            renvoyerLEntiteSauvegardee();

            assertThat(reservationService.annulerReservation(1).getStatut())
                    .isEqualTo(ReservationStatut.ANNULEE);
        }

        @Test
        @DisplayName("DISPONIBLE devient ANNULEE")
        void depuisDisponible() {
            when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation(ReservationStatut.DISPONIBLE)));
            renvoyerLEntiteSauvegardee();

            assertThat(reservationService.annulerReservation(1).getStatut())
                    .isEqualTo(ReservationStatut.ANNULEE);
        }

        @Test
        @DisplayName("RG-06 : ANNULEE, EXPIREE et HONOREE sont des etats terminaux")
        void etatsTerminaux() {
            for (ReservationStatut terminal : List.of(ReservationStatut.ANNULEE,
                    ReservationStatut.EXPIREE, ReservationStatut.HONOREE)) {

                when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation(terminal)));

                assertThatThrownBy(() -> reservationService.annulerReservation(1))
                        .as("statut %s", terminal)
                        .isInstanceOf(BusinessRuleException.class)
                        .hasMessageContaining("RG-06");
            }

            verify(reservationRepository, never()).save(any());
        }

        @Test
        @DisplayName("404 sur une reservation inexistante")
        void inexistante() {
            when(reservationRepository.findById(999)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> reservationService.annulerReservation(999))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    // ------------------------------------------------------- retour de livre

    @Nested
    @DisplayName("Retour d'un exemplaire")
    class SignalerRetour {

        @Test
        @DisplayName("Identifiant nul : aucune lecture, aucune ecriture")
        void livreNul() {
            assertThat(reservationService.signalerRetour(null)).isEmpty();

            verify(reservationRepository, never()).save(any());
            verify(reservationRepository, never())
                    .findByLivreBookIdAndStatutOrderByDateReservationAsc(anyInt(), any());
        }

        @Test
        @DisplayName("Personne n'attend ce livre : rien n'est promu")
        void fileVide() {
            when(reservationRepository.findByStatutInAndDateExpirationBefore(anyList(), any()))
                    .thenReturn(List.of());
            when(reservationRepository.findByLivreBookIdAndStatutOrderByDateReservationAsc(
                    LIVRE_ID, ReservationStatut.EN_ATTENTE)).thenReturn(List.of());

            assertThat(reservationService.signalerRetour(LIVRE_ID)).isEmpty();

            verify(reservationRepository, never()).save(any());
        }

        @Test
        @DisplayName("Le premier de la file passe DISPONIBLE, echeance inchangee")
        void premierDeLaFilePromu() {
            Reservation attente = new Reservation();
            attente.setReservationId(1);
            attente.setLivre(livreIndisponible);
            attente.setAdherent(adherent);
            attente.setStatut(ReservationStatut.EN_ATTENTE);
            attente.setDateReservation(new java.util.Date());
            java.util.Date echeance = new java.util.Date();
            attente.setDateExpiration(echeance);

            when(reservationRepository.findByStatutInAndDateExpirationBefore(anyList(), any()))
                    .thenReturn(List.of());
            when(reservationRepository.findByLivreBookIdAndStatutOrderByDateReservationAsc(
                    LIVRE_ID, ReservationStatut.EN_ATTENTE)).thenReturn(List.of(attente));
            renvoyerLEntiteSauvegardee();

            assertThat(reservationService.signalerRetour(LIVRE_ID))
                    .get()
                    .extracting(ReservationResponse::getStatut)
                    .isEqualTo(ReservationStatut.DISPONIBLE);

            // RG-04 fixe la validite a compter de la reservation, pas de la mise
            // a disposition : l'echeance ne bouge pas.
            assertThat(attente.getDateExpiration()).isEqualTo(echeance);
        }
    }

    // ---------------------------------------------------------- consultation

    @Nested
    @DisplayName("Consultation : choix de la requete selon les filtres")
    class Filtres {

        @Test
        @DisplayName("Sans filtre : findAll")
        void aucunFiltre() {
            when(reservationRepository.findAll()).thenReturn(List.of());

            reservationService.listReservations(null, null);

            verify(reservationRepository).findAll();
        }

        @Test
        @DisplayName("Statut seul : findByStatut")
        void statutSeul() {
            when(reservationRepository.findByStatut(ReservationStatut.EN_ATTENTE)).thenReturn(List.of());

            reservationService.listReservations(ReservationStatut.EN_ATTENTE, null);

            verify(reservationRepository).findByStatut(ReservationStatut.EN_ATTENTE);
            verify(reservationRepository, never()).findAll();
        }

        @Test
        @DisplayName("Adherent seul : findByAdherentUserId")
        void adherentSeul() {
            when(reservationRepository.findByAdherentUserId(ADHERENT_ID)).thenReturn(List.of());

            reservationService.listReservations(null, ADHERENT_ID);

            verify(reservationRepository).findByAdherentUserId(ADHERENT_ID);
        }

        @Test
        @DisplayName("Les deux filtres : requete combinee, pas de filtrage en memoire")
        void filtresCombines() {
            when(reservationRepository.findByAdherentUserIdAndStatut(ADHERENT_ID, ReservationStatut.EN_ATTENTE))
                    .thenReturn(List.of());

            reservationService.listReservations(ReservationStatut.EN_ATTENTE, ADHERENT_ID);

            verify(reservationRepository).findByAdherentUserIdAndStatut(ADHERENT_ID, ReservationStatut.EN_ATTENTE);
            verify(reservationRepository, never()).findAll();
            verify(reservationRepository, never()).findByStatut(any());
        }
    }
}
