package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.exceptions.BusinessRuleException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import com.ibizabroker.bibliotheque.fixtures.ReservationTestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regles de gestion RG-01 a RG-06 du module Reservation, jouees sur le jeu de
 * donnees {@link ReservationTestFixtures}.
 *
 * <p>Repartition des roles : A1 mene les scenarios nominaux et les refus
 * unitaires, A2 sert exclusivement a saturer le quota de RG-03, A3 reste
 * l'emprunteur et ne reserve jamais rien.
 */
@SpringBootTest
@Transactional
class ReservationServiceTest {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private BorrowRepository borrowRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private ReservationTestFixtures fixtures;

    @BeforeEach
    void preparerLeJeuDeDonnees() {
        fixtures = ReservationTestFixtures.seed(
                booksRepository, usersRepository, roleRepository, borrowRepository, passwordEncoder);
    }

    @Nested
    @DisplayName("Validation de la demande")
    class Validation {

        @Test
        @DisplayName("une demande sans livreId est refusee, et le message nomme le champ")
        void livreIdManquant() {
            ReservationRequest demande = new ReservationRequest();
            demande.setAdherentId(fixtures.getA1().getUserId());

            assertThatThrownBy(() -> reservationService.createReservation(demande))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("livreId");
        }

        @Test
        @DisplayName("une demande sans adherentId est refusee, et le message nomme le champ")
        void adherentIdManquant() {
            ReservationRequest demande = new ReservationRequest();
            demande.setLivreId(fixtures.getL2().getBookId());

            assertThatThrownBy(() -> reservationService.createReservation(demande))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("adherentId");
        }

        @Test
        @DisplayName("un livre inconnu est un 404, pas une violation de regle")
        void livreInconnu() {
            assertThatThrownBy(() -> reservationService.createReservation(
                    demande(999_999, fixtures.getA1().getUserId())))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Livre");
        }

        @Test
        @DisplayName("un adherent inconnu est un 404, pas une violation de regle")
        void adherentInconnu() {
            assertThatThrownBy(() -> reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), 999_999)))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessageContaining("Utilisateur");
        }
    }

    @Nested
    @DisplayName("RG-01 : on ne reserve qu'un livre indisponible")
    class Rg01 {

        @Test
        @DisplayName("A1 ne peut pas reserver L1, qui est disponible")
        void reserverUnLivreDisponibleEstRefuse() {
            assertThatThrownBy(() -> reservationService.createReservation(
                    demande(fixtures.getL1().getBookId(), fixtures.getA1().getUserId())))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-01")
                    .hasMessageContaining(ReservationTestFixtures.L1_NOM);
        }

        @Test
        @DisplayName("A1 peut reserver L2, emprunte par A3 et non rendu")
        void reserverUnLivreEmprunteEstAccepte() {
            ReservationResponse reservation = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));

            assertThat(reservation.getReservationId()).isNotNull();
            assertThat(reservation.getLivreId()).isEqualTo(fixtures.getL2().getBookId());
            assertThat(reservation.getAdherentId()).isEqualTo(fixtures.getA1().getUserId());
            assertThat(reservation.getStatut()).isEqualTo(ReservationStatut.EN_ATTENTE);
        }

        @Test
        @DisplayName("le retour de L2 par A3 le rend a nouveau non reservable")
        void unLivreRenduRedevientNonReservable() {
            // On rend l'exemplaire comme le fait BorrowController#returnBook.
            Books l2 = fixtures.getL2();
            l2.returnBook();
            booksRepository.save(l2);

            assertThatThrownBy(() -> reservationService.createReservation(
                    demande(l2.getBookId(), fixtures.getA1().getUserId())))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-01");
        }
    }

    @Nested
    @DisplayName("RG-02 : une seule reservation active par adherent et par livre")
    class Rg02 {

        @Test
        @DisplayName("A1 ne peut pas reserver L2 deux fois")
        void deuxiemeReservationSurLeMemeLivreRefusee() {
            reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));

            assertThatThrownBy(() -> reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId())))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-02");
        }

        @Test
        @DisplayName("A2 peut reserver L2 alors que A1 l'a deja reserve : la regle est par adherent")
        void laRegleNeVautQuePourLeMemeAdherent() {
            reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));

            ReservationResponse reservationDeA2 = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA2().getUserId()));

            assertThat(reservationDeA2.getStatut()).isEqualTo(ReservationStatut.EN_ATTENTE);
        }

        @Test
        @DisplayName("apres annulation, A1 peut reserver L2 de nouveau : seules les actives comptent")
        void uneReservationAnnuleeNeBloquePlus() {
            ReservationResponse premiere = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));
            reservationService.annulerReservation(premiere.getReservationId());

            ReservationResponse seconde = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));

            assertThat(seconde.getReservationId()).isNotEqualTo(premiere.getReservationId());
            assertThat(seconde.getStatut()).isEqualTo(ReservationStatut.EN_ATTENTE);
        }
    }

    @Nested
    @DisplayName("RG-03 : trois reservations actives simultanees au maximum")
    class Rg03 {

        @Test
        @DisplayName("A2 sature son quota sur L2, L3, L4 puis se voit refuser L5")
        void quatriemeReservationActiveRefusee() {
            Integer a2 = fixtures.getA2().getUserId();

            reservationService.createReservation(demande(fixtures.getL2().getBookId(), a2));
            reservationService.createReservation(demande(fixtures.getL3().getBookId(), a2));
            reservationService.createReservation(demande(fixtures.getL4().getBookId(), a2));

            assertThatThrownBy(() -> reservationService.createReservation(
                    demande(fixtures.getL5().getBookId(), a2)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-03");

            assertThat(reservationService.listReservations(ReservationStatut.EN_ATTENTE, a2))
                    .as("le quota reste a trois, la quatrieme n'a pas ete enregistree")
                    .hasSize(3);
        }

        @Test
        @DisplayName("annuler une reservation libere une place du quota")
        void uneAnnulationLibereUnePlace() {
            Integer a2 = fixtures.getA2().getUserId();

            ReservationResponse premiere =
                    reservationService.createReservation(demande(fixtures.getL2().getBookId(), a2));
            reservationService.createReservation(demande(fixtures.getL3().getBookId(), a2));
            reservationService.createReservation(demande(fixtures.getL4().getBookId(), a2));

            reservationService.annulerReservation(premiere.getReservationId());

            ReservationResponse quatrieme =
                    reservationService.createReservation(demande(fixtures.getL5().getBookId(), a2));

            assertThat(quatrieme.getStatut()).isEqualTo(ReservationStatut.EN_ATTENTE);
            assertThat(reservationService.listReservations(ReservationStatut.EN_ATTENTE, a2)).hasSize(3);
        }

        @Test
        @DisplayName("le quota est par adherent : celui de A2 n'affecte pas A1")
        void leQuotaEstIndividuel() {
            Integer a2 = fixtures.getA2().getUserId();
            reservationService.createReservation(demande(fixtures.getL2().getBookId(), a2));
            reservationService.createReservation(demande(fixtures.getL3().getBookId(), a2));
            reservationService.createReservation(demande(fixtures.getL4().getBookId(), a2));

            ReservationResponse reservationDeA1 = reservationService.createReservation(
                    demande(fixtures.getL5().getBookId(), fixtures.getA1().getUserId()));

            assertThat(reservationDeA1.getStatut()).isEqualTo(ReservationStatut.EN_ATTENTE);
        }
    }

    @Nested
    @DisplayName("RG-04 : dateExpiration = dateReservation + 7 jours")
    class Rg04 {

        @Test
        @DisplayName("les deux dates sont posees par le serveur et separees de sept jours")
        void expirationASeptJours() {
            ReservationResponse reservation = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));

            assertThat(reservation.getDateReservation()).isNotNull();
            assertThat(reservation.getDateExpiration()).isNotNull();

            Duration ecart = Duration.between(
                    reservation.getDateReservation().toInstant(),
                    reservation.getDateExpiration().toInstant());

            assertThat(ecart).isEqualTo(Duration.ofDays(7));
        }
    }

    @Nested
    @DisplayName("RG-05 et RG-06 : cycle de vie du statut")
    class Rg05EtRg06 {

        @Test
        @DisplayName("RG-05 : une reservation EN_ATTENTE peut etre annulee")
        void annulerUneReservationEnAttente() {
            ReservationResponse reservation = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));

            ReservationResponse annulee =
                    reservationService.annulerReservation(reservation.getReservationId());

            assertThat(annulee.getStatut()).isEqualTo(ReservationStatut.ANNULEE);
        }

        @Test
        @DisplayName("RG-06 : une reservation deja ANNULEE ne change plus d'etat")
        void annulerDeuxFoisEstRefuse() {
            ReservationResponse reservation = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));
            reservationService.annulerReservation(reservation.getReservationId());

            assertThatThrownBy(() ->
                    reservationService.annulerReservation(reservation.getReservationId()))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("RG-06");
        }

        @Test
        @DisplayName("annuler une reservation inconnue est un 404")
        void annulerUneReservationInconnue() {
            assertThatThrownBy(() -> reservationService.annulerReservation(999_999))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Consultation et suppression")
    class Consultation {

        @Test
        @DisplayName("la liste se filtre par adherent et par statut")
        void listeFiltree() {
            Integer a1 = fixtures.getA1().getUserId();
            Integer a2 = fixtures.getA2().getUserId();

            ReservationResponse deA1 =
                    reservationService.createReservation(demande(fixtures.getL2().getBookId(), a1));
            reservationService.createReservation(demande(fixtures.getL3().getBookId(), a2));
            reservationService.annulerReservation(deA1.getReservationId());

            assertThat(reservationService.listReservations(null, null)).hasSize(2);
            assertThat(reservationService.listReservations(null, a1)).hasSize(1);
            assertThat(reservationService.listReservations(ReservationStatut.ANNULEE, null))
                    .extracting(ReservationResponse::getReservationId)
                    .containsExactly(deA1.getReservationId());
            assertThat(reservationService.listReservations(ReservationStatut.EN_ATTENTE, a1)).isEmpty();
        }

        @Test
        @DisplayName("la consultation par id renvoie le livre et l'adherent")
        void consultationParId() {
            ReservationResponse creee = reservationService.createReservation(
                    demande(fixtures.getL3().getBookId(), fixtures.getA1().getUserId()));

            ReservationResponse relue =
                    reservationService.getReservationById(creee.getReservationId());

            assertThat(relue.getLivreNom()).isEqualTo(ReservationTestFixtures.L3_NOM);
            assertThat(relue.getAdherentNom()).isEqualTo(fixtures.getA1().getName());
        }

        @Test
        @DisplayName("la suppression retire bien la reservation")
        void suppression() {
            ReservationResponse creee = reservationService.createReservation(
                    demande(fixtures.getL2().getBookId(), fixtures.getA1().getUserId()));

            reservationService.deleteReservation(creee.getReservationId());

            assertThatThrownBy(() -> reservationService.getReservationById(creee.getReservationId()))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        @DisplayName("supprimer une reservation inconnue est un 404")
        void suppressionInconnue() {
            assertThatThrownBy(() -> reservationService.deleteReservation(999_999))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    /** Raccourci de lecture : le DTO d'entree ne porte que les deux identifiants. */
    private ReservationRequest demande(Integer livreId, Integer adherentId) {
        ReservationRequest demande = new ReservationRequest();
        demande.setLivreId(livreId);
        demande.setAdherentId(adherentId);
        return demande;
    }
}
