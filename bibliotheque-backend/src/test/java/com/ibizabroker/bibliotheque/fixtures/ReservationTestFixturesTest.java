package com.ibizabroker.bibliotheque.fixtures;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifie que le jeu de donnees respecte sa propre specification.
 *
 * <p>Une fixture fausse produit des tests metier verts pour de mauvaises raisons :
 * si L2 gardait un exemplaire en stock, RG-01 le refuserait et l'on croirait a un
 * bug du service. Ces assertions verrouillent donc l'etat initial avant que les
 * tests de regles ne s'appuient dessus.
 */
@SpringBootTest
@Transactional
class ReservationTestFixturesTest {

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

    @Test
    @DisplayName("L1 est disponible : exemplaires en stock et aucun emprunt")
    void l1EstDisponible() {
        Books l1 = fixtures.getL1();

        assertThat(l1.getBookName()).isEqualTo(ReservationTestFixtures.L1_NOM);
        assertThat(l1.getNoOfCopies())
                .as("L1 doit rester disponible, sinon RG-01 ne peut pas etre teste")
                .isEqualTo(ReservationTestFixtures.L1_EXEMPLAIRES);
        assertThat(borrowRepository.findByBookId(l1.getBookId()))
                .as("aucun emprunt ne doit concerner L1")
                .isEmpty();
    }

    @Test
    @DisplayName("L2 a L5 sont indisponibles : plus aucun exemplaire en stock")
    void l2AL5SontIndisponibles() {
        assertThat(fixtures.getLivresEmpruntes())
                .hasSize(4)
                .allSatisfy(livre -> assertThat(livre.getNoOfCopies())
                        .as("%s doit etre indisponible pour etre reservable (RG-01)", livre.getBookName())
                        .isZero());

        assertThat(fixtures.getLivresEmpruntes())
                .extracting(Books::getBookName)
                .containsExactly(
                        ReservationTestFixtures.L2_NOM,
                        ReservationTestFixtures.L3_NOM,
                        ReservationTestFixtures.L4_NOM,
                        ReservationTestFixtures.L5_NOM);
    }

    @Test
    @DisplayName("A3 detient les quatre emprunts, tous non rendus")
    void a3DetientQuatreEmpruntsNonRendus() {
        Integer a3Id = fixtures.getA3().getUserId();

        List<Borrow> emprunts = borrowRepository.findByUserId(a3Id);

        assertThat(emprunts).hasSize(4);
        assertThat(emprunts)
                .allSatisfy(emprunt -> {
                    assertThat(emprunt.getUserId()).isEqualTo(a3Id);
                    assertThat(emprunt.getIssueDate()).isNotNull();
                    assertThat(emprunt.getDueDate()).isNotNull();
                    assertThat(emprunt.getReturnDate())
                            .as("un emprunt en cours n'a pas de date de retour")
                            .isNull();
                });
        assertThat(emprunts)
                .extracting(Borrow::getBookId)
                .containsExactlyInAnyOrder(
                        fixtures.getL2().getBookId(),
                        fixtures.getL3().getBookId(),
                        fixtures.getL4().getBookId(),
                        fixtures.getL5().getBookId());
    }

    @Test
    @DisplayName("A1 et A2 sont des adherents distincts, sans emprunt")
    void a1EtA2NEmpruntentRien() {
        assertThat(fixtures.getA1().getUserId()).isNotEqualTo(fixtures.getA2().getUserId());
        assertThat(fixtures.getA1().getUsername()).isEqualTo(ReservationTestFixtures.A1_USERNAME);
        assertThat(fixtures.getA2().getUsername()).isEqualTo(ReservationTestFixtures.A2_USERNAME);

        assertThat(borrowRepository.findByUserId(fixtures.getA1().getUserId())).isEmpty();
        assertThat(borrowRepository.findByUserId(fixtures.getA2().getUserId())).isEmpty();
    }
}
