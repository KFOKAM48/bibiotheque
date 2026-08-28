package com.ibizabroker.bibliotheque.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.RoleRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.Role;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.fixtures.ReservationTestFixtures;
import com.ibizabroker.bibliotheque.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Calendar;
import java.util.Set;

import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Socle des tests de la couche web : contexte Spring complet, MockMvc traversant
 * la vraie chaine de filtres de securite, base H2 rendue au test suivant par le
 * rollback de {@code @Transactional}.
 *
 * <p>Deux precisions sur ce montage :
 * <ol>
 *   <li><b>La securite n'est pas desactivee.</b> {@code @AutoConfigureMockMvc}
 *       monte le {@code springSecurityFilterChain} : les 401 et 403 observes ici
 *       sont ceux que produirait l'application demarree, pas une simulation.
 *       Les jetons sont donc de vrais JWT obtenus via {@code POST /authenticate},
 *       et non des {@code @WithMockUser}, ce qui couvre au passage
 *       {@code JwtRequestFilter} et {@code JwtUtil}.</li>
 *   <li><b>Le rollback fonctionne malgre MockMvc.</b> MockMvc appelle le
 *       DispatcherServlet dans le thread du test : la transaction de test est
 *       celle que voient les controleurs, donc les donnees semees par
 *       {@link ReservationTestFixtures} sont visibles sans commit, et tout
 *       disparait a la fin du test.</li>
 * </ol>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestBase {

    /** Role administrateur, tel que nomme par {@code DataSeeder} et la migration V2. */
    protected static final String ROLE_ADMIN = "Admin";

    /** Compte administrateur cree pour les tests ; le mot de passe reprend l'identifiant. */
    protected static final String ADMIN_USERNAME = "qa-admin";

    @Autowired
    protected MockMvc mockMvc;

    /**
     * Mapper des tests, construit ici et non injecte : Spring Boot 4 n'expose
     * plus d'{@link ObjectMapper} dans le contexte. Il ne sert qu'a fabriquer les
     * corps de requete et a relire les reponses, jamais a decider du format de
     * l'API — les assertions de forme passent par {@code jsonPath}.
     */
    protected final ObjectMapper json = new ObjectMapper();

    @Autowired
    protected BooksRepository booksRepository;

    @Autowired
    protected UsersRepository usersRepository;

    @Autowired
    protected RoleRepository roleRepository;

    @Autowired
    protected BorrowRepository borrowRepository;

    @Autowired
    protected ReservationRepository reservationRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    /**
     * Le balayage RG-04 est desactive en test
     * ({@code app.reservation.expiration.enabled=false}) : les tests qui le
     * concernent le declenchent eux-memes par ce service.
     */
    @Autowired
    protected ReservationService reservationService;

    protected ReservationTestFixtures fixtures;

    @BeforeEach
    void preparerLeJeuDeDonnees() {
        fixtures = ReservationTestFixtures.seed(
                booksRepository, usersRepository, roleRepository, borrowRepository, passwordEncoder);
    }

    /**
     * Joue {@code POST /authenticate} et renvoie le jeton du corps de reponse.
     * Echoue le test si l'authentification ne repond pas 200.
     */
    protected String jeton(String username, String motDePasse) throws Exception {
        String corps = mockMvc.perform(post("/authenticate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(identifiants(username, motDePasse)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode reponse = json.readTree(corps);
        return reponse.get("jwtToken").asText();
    }

    /** En-tete pret a coller sur une requete : {@code Bearer <jeton>}. */
    protected String bearer(String username, String motDePasse) throws Exception {
        return "Bearer " + jeton(username, motDePasse);
    }

    /** Jeton d'un compte portant le role Admin, cree a la demande. */
    protected String bearerAdmin() throws Exception {
        if (usersRepository.findByUsername(ADMIN_USERNAME).isEmpty()) {
            creerCompte(ADMIN_USERNAME, "QA - Administrateur", ROLE_ADMIN);
        }
        return bearer(ADMIN_USERNAME, ADMIN_USERNAME);
    }

    /**
     * Jeton de A1, adherent sans role Admin : le compte qui doit se heurter aux
     * 403 des routes {@code @PreAuthorize("hasRole('Admin')")}.
     */
    protected String bearerAdherent() throws Exception {
        return bearer(ReservationTestFixtures.A1_USERNAME, ReservationTestFixtures.A1_USERNAME);
    }

    /**
     * Cree un compte dont le mot de passe reprend l'identifiant.
     *
     * <p>Le role est repris de la base s'il existe deja : {@code role} est une
     * table de reference, en reinserer un homonyme creerait une seconde ligne
     * « Admin » au lieu de pointer sur celle qui existe.
     */
    protected Users creerCompte(String username, String nom, String roleName) {
        Role role = roleRepository.findByRoleName(roleName).orElseGet(() -> {
            Role nouveau = new Role();
            nouveau.setRoleName(roleName);
            return roleRepository.save(nouveau);
        });

        Users compte = new Users();
        compte.setUsername(username);
        compte.setName(nom);
        compte.setPassword(passwordEncoder.encode(username));
        compte.setRole(Set.of(role));
        return usersRepository.save(compte);
    }

    /** En-tete d'authentification, nomme pour ne pas le repeter partout. */
    protected static final String AUTH = "Authorization";

    private String jetonAdminCache;
    private String jetonA1Cache;

    /**
     * Jeton administrateur, calcule une fois par test.
     *
     * <p>C'est l'identite par defaut des methodes {@code postAuth} et consorts :
     * un administrateur agit sur les enregistrements de tout le monde, ce qui
     * laisse les tests de regles de gestion s'exprimer sans se preoccuper de
     * savoir a qui appartient quoi. Les tests d'habilitation, eux, utilisent
     * explicitement {@link #jetonA1()}.
     */
    protected String jetonAdmin() throws Exception {
        if (jetonAdminCache == null) {
            jetonAdminCache = bearerAdmin();
        }
        return jetonAdminCache;
    }

    /** Jeton de A1, adherent sans role Admin. */
    protected String jetonA1() throws Exception {
        if (jetonA1Cache == null) {
            jetonA1Cache = bearerAdherent();
        }
        return jetonA1Cache;
    }

    protected MockHttpServletRequestBuilder postAuth(String url, Object... vars) throws Exception {
        return post(url, vars).header(AUTH, jetonAdmin());
    }

    protected MockHttpServletRequestBuilder getAuth(String url, Object... vars) throws Exception {
        return get(url, vars).header(AUTH, jetonAdmin());
    }

    protected MockHttpServletRequestBuilder putAuth(String url, Object... vars) throws Exception {
        return put(url, vars).header(AUTH, jetonAdmin());
    }

    protected MockHttpServletRequestBuilder patchAuth(String url, Object... vars) throws Exception {
        return patch(url, vars).header(AUTH, jetonAdmin());
    }

    protected MockHttpServletRequestBuilder deleteAuth(String url, Object... vars) throws Exception {
        return delete(url, vars).header(AUTH, jetonAdmin());
    }

    /**
     * Recule l'echeance d'une reservation d'un jour dans le passe.
     *
     * <p>Aucune route ne permet de poser {@code dateExpiration} — le serveur la
     * calcule lui-meme, ce qui est precisement ce que verifie RG-04. Simuler le
     * temps qui passe demande donc d'ecrire directement en base ; l'alternative
     * serait d'injecter une horloge dans le service, ce qui n'a pas ete fait ici
     * pour ne pas remanier du code de production au-dela du correctif.
     */
    protected void forcerEcheanceDepassee(int reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();
        Calendar hier = Calendar.getInstance();
        hier.add(Calendar.DAY_OF_MONTH, -1);
        reservation.setDateExpiration(hier.getTime());
        reservationRepository.save(reservation);
    }

    /** Corps JSON de {@code POST /authenticate}. */
    protected String identifiants(String username, String motDePasse) throws Exception {
        return json.writeValueAsString(new java.util.LinkedHashMap<>() {{
            put("username", username);
            put("password", motDePasse);
        }});
    }

    /** Corps JSON de {@code POST /api/reservations}. */
    protected String demandeDeReservation(Object livreId, Object adherentId) throws Exception {
        java.util.Map<String, Object> corps = new java.util.LinkedHashMap<>();
        if (livreId != null) {
            corps.put("livreId", livreId);
        }
        if (adherentId != null) {
            corps.put("adherentId", adherentId);
        }
        return json.writeValueAsString(corps);
    }
}
