package com.ibizabroker.bibliotheque.fixtures;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * Jeu de donnees de reference du module Reservation.
 *
 * <p>Il reproduit la situation decrite par l'exercice de la seance 2 :
 * <ul>
 *   <li><b>L1</b> : livre disponible, aucun emprunt en cours ;</li>
 *   <li><b>L2 a L5</b> : quatre livres empruntes et non rendus, tous detenus par A3 ;</li>
 *   <li><b>A1</b> : adherent reservataire principal, sans aucune reservation au depart ;</li>
 *   <li><b>A2</b> : adherent dedie aux tests de saturation du quota (RG-03) ;</li>
 *   <li><b>A3</b> : adherent emprunteur, detenteur de L2, L3, L4 et L5.</li>
 * </ul>
 *
 * <p>Deux points de modelisation guident cette classe, tous deux imposes par le
 * code existant du projet :
 * <ol>
 *   <li>Un emprunt en cours n'est pas une relation JPA : {@link Borrow} est une
 *       table plate (bookId, userId, dates). « Non rendu » se traduit par
 *       {@code returnDate == null}, comme le fait {@code BorrowController#returnBook}
 *       qui ne renseigne cette date qu'au retour.</li>
 *   <li>La disponibilite d'un livre se lit sur {@code Books.noOfCopies}, et c'est
 *       ce champ que RG-01 interroge. Un emprunt doit donc <b>aussi</b> sortir
 *       l'exemplaire du stock. On passe pour cela par {@link Books#borrowBook()},
 *       la meme methode de domaine que {@code BorrowController#borrowBook}, plutot
 *       que de poser {@code noOfCopies} a zero a la main.</li>
 * </ol>
 *
 * <p>Consequence directe : L2 a L5 sont reservables (RG-01 les voit indisponibles)
 * et L1 ne l'est pas. Les quatre livres empruntes sont exactement ce qu'il faut
 * pour saturer le quota de trois reservations actives de RG-03 puis se faire
 * refuser la quatrieme.
 *
 * <p><b>Usage.</b> La methode {@link #seed} doit s'executer dans une transaction
 * ouverte : {@code Users.role} est en {@code CascadeType.ALL}, donc le
 * {@link Role} rattache a un nouvel adherent doit encore etre gere par le
 * contexte de persistance — hors transaction il est detache et Hibernate leve
 * {@code PersistentObjectException}. C'est la meme contrainte que celle
 * documentee dans {@code DataSeeder}. Annoter la classe de test
 * {@code @Transactional} suffit, et offre en prime le rollback entre les tests.
 *
 * <pre>{@code
 * @SpringBootTest
 * @Transactional
 * class MonTest {
 *     @BeforeEach
 *     void preparer() {
 *         fixtures = ReservationTestFixtures.seed(
 *                 booksRepository, usersRepository, roleRepository,
 *                 borrowRepository, passwordEncoder);
 *     }
 * }
 * }</pre>
 */
public final class ReservationTestFixtures {

    // Les cles L1-L5 et A1-A3 sont portees par les donnees elles-memes : un
    // echec de test affiche « L3 - Une saison au Congo » et non un id numerique
    // opaque, et l'on sait immediatement de quel element du scenario il s'agit.
    public static final String L1_NOM = "L1 - Le Petit Prince";
    public static final String L2_NOM = "L2 - L'Etranger";
    public static final String L3_NOM = "L3 - Une saison au Congo";
    public static final String L4_NOM = "L4 - Structure and Interpretation of Computer Programs";
    public static final String L5_NOM = "L5 - Things Fall Apart";

    public static final String A1_USERNAME = "a1-reservataire";
    public static final String A2_USERNAME = "a2-quota";
    public static final String A3_USERNAME = "a3-emprunteur";

    /** Nombre d'exemplaires de L1, le seul livre disponible du jeu de donnees. */
    public static final int L1_EXEMPLAIRES = 3;

    /**
     * Les livres empruntes n'ont qu'un seul exemplaire : l'emprunt de A3 suffit
     * alors a les rendre indisponibles, sans stock residuel qui ferait passer
     * RG-01 pour un faux negatif.
     */
    private static final int EXEMPLAIRE_UNIQUE = 1;

    /** Duree d'un emprunt, alignee sur {@code BorrowController#borrowBook}. */
    private static final int DUREE_EMPRUNT_JOURS = 7;

    /** Role fonctionnel des trois adherents. Voir {@code DataSeeder}. */
    private static final String ROLE_ADHERENT = "User";

    private final Books l1;
    private final Books l2;
    private final Books l3;
    private final Books l4;
    private final Books l5;

    private final Users a1;
    private final Users a2;
    private final Users a3;

    private final List<Borrow> empruntsActifsDeA3;

    private ReservationTestFixtures(Books l1, Books l2, Books l3, Books l4, Books l5,
                                    Users a1, Users a2, Users a3,
                                    List<Borrow> empruntsActifsDeA3) {
        this.l1 = l1;
        this.l2 = l2;
        this.l3 = l3;
        this.l4 = l4;
        this.l5 = l5;
        this.a1 = a1;
        this.a2 = a2;
        this.a3 = a3;
        this.empruntsActifsDeA3 = empruntsActifsDeA3;
    }

    /**
     * Insere l'integralite du jeu de donnees et renvoie les entites persistees,
     * identifiants generes compris.
     *
     * <p>A appeler depuis un {@code @BeforeEach} d'une classe de test annotee
     * {@code @Transactional} (voir la javadoc de la classe).
     */
    public static ReservationTestFixtures seed(BooksRepository booksRepository,
                                               UsersRepository usersRepository,
                                               RoleRepository roleRepository,
                                               BorrowRepository borrowRepository,
                                               PasswordEncoder passwordEncoder) {

        Role roleAdherent = findOrCreateRole(roleRepository, ROLE_ADHERENT);

        Users a1 = adherent(usersRepository, passwordEncoder, roleAdherent,
                A1_USERNAME, "A1 - Reservataire principal");
        Users a2 = adherent(usersRepository, passwordEncoder, roleAdherent,
                A2_USERNAME, "A2 - Saturation de quota");
        Users a3 = adherent(usersRepository, passwordEncoder, roleAdherent,
                A3_USERNAME, "A3 - Emprunteur");

        // L1 garde ses exemplaires : aucun emprunt ne le concerne.
        Books l1 = booksRepository.save(
                livre(L1_NOM, "Antoine de Saint-Exupery", "Conte", L1_EXEMPLAIRES));

        Books l2 = booksRepository.save(
                livre(L2_NOM, "Albert Camus", "Roman", EXEMPLAIRE_UNIQUE));
        Books l3 = booksRepository.save(
                livre(L3_NOM, "Aime Cesaire", "Theatre", EXEMPLAIRE_UNIQUE));
        Books l4 = booksRepository.save(
                livre(L4_NOM, "Abelson & Sussman", "Informatique", EXEMPLAIRE_UNIQUE));
        Books l5 = booksRepository.save(
                livre(L5_NOM, "Chinua Achebe", "Roman", EXEMPLAIRE_UNIQUE));

        // Les quatre emprunts actifs de A3. Chacun sort son exemplaire du stock,
        // ce qui rend le livre indisponible et donc reservable au sens de RG-01.
        List<Borrow> empruntsActifsDeA3 = new ArrayList<>();
        for (Books livreEmprunte : List.of(l2, l3, l4, l5)) {
            empruntsActifsDeA3.add(emprunterSansRendre(
                    booksRepository, borrowRepository, livreEmprunte, a3));
        }

        return new ReservationTestFixtures(l1, l2, l3, l4, l5, a1, a2, a3,
                List.copyOf(empruntsActifsDeA3));
    }

    /**
     * Cree un emprunt en cours : l'exemplaire quitte le stock et aucune date de
     * retour n'est posee. Reproduit le geste de {@code BorrowController#borrowBook}.
     */
    private static Borrow emprunterSansRendre(BooksRepository booksRepository,
                                              BorrowRepository borrowRepository,
                                              Books livre,
                                              Users emprunteur) {
        livre.borrowBook();
        booksRepository.save(livre);

        Date dateEmprunt = new Date();
        Calendar echeance = Calendar.getInstance();
        echeance.setTime(dateEmprunt);
        echeance.add(Calendar.DATE, DUREE_EMPRUNT_JOURS);

        Borrow emprunt = new Borrow();
        emprunt.setBookId(livre.getBookId());
        emprunt.setUserId(emprunteur.getUserId());
        emprunt.setIssueDate(dateEmprunt);
        emprunt.setDueDate(echeance.getTime());
        // returnDate volontairement laissee a null : c'est ce qui fait
        // qu'un emprunt est « en cours » dans ce projet.
        emprunt.setReturnDate(null);

        return borrowRepository.save(emprunt);
    }

    private static Role findOrCreateRole(RoleRepository roleRepository, String roleName) {
        return roleRepository.findByRoleName(roleName).orElseGet(() -> {
            Role role = new Role();
            role.setRoleName(roleName);
            return roleRepository.save(role);
        });
    }

    private static Users adherent(UsersRepository usersRepository,
                                  PasswordEncoder passwordEncoder,
                                  Role role,
                                  String username,
                                  String name) {
        Users adherent = new Users();
        adherent.setUsername(username);
        adherent.setName(name);
        // Le mot de passe reprend le username : sans interet pour les tests de
        // service, mais indispensable des qu'un test passe par /authenticate.
        adherent.setPassword(passwordEncoder.encode(username));
        adherent.setRole(Set.of(role));
        return usersRepository.save(adherent);
    }

    private static Books livre(String nom, String auteur, String genre, int exemplaires) {
        Books livre = new Books();
        livre.setBookName(nom);
        livre.setBookAuthor(auteur);
        livre.setBookGenre(genre);
        livre.setNoOfCopies(exemplaires);
        return livre;
    }

    /** L1 : le seul livre disponible du jeu de donnees. */
    public Books getL1() {
        return l1;
    }

    /** L2 : emprunte et non rendu par A3. */
    public Books getL2() {
        return l2;
    }

    /** L3 : emprunte et non rendu par A3. */
    public Books getL3() {
        return l3;
    }

    /** L4 : emprunte et non rendu par A3. */
    public Books getL4() {
        return l4;
    }

    /** L5 : emprunte et non rendu par A3. */
    public Books getL5() {
        return l5;
    }

    /** A1 : reservataire principal. */
    public Users getA1() {
        return a1;
    }

    /** A2 : adherent des tests de saturation de quota. */
    public Users getA2() {
        return a2;
    }

    /** A3 : emprunteur detenant L2, L3, L4 et L5. */
    public Users getA3() {
        return a3;
    }

    /** Les quatre emprunts en cours de A3, dans l'ordre L2, L3, L4, L5. */
    public List<Borrow> getEmpruntsActifsDeA3() {
        return empruntsActifsDeA3;
    }

    /** Les quatre livres indisponibles, dans l'ordre L2, L3, L4, L5. */
    public List<Books> getLivresEmpruntes() {
        return List.of(l2, l3, l4, l5);
    }
}
