package com.ibizabroker.bibliotheque.api;

import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.fixtures.ReservationTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Gestion des comptes et des roles : {@code /admin/users}, {@code /admin/roles}
 * et {@code /me}.
 *
 * <p>C'etait le groupe le plus expose du projet — {@code POST /admin/users}
 * avait son {@code @PreAuthorize} commente, {@code username} n'avait aucune
 * contrainte d'unicite, et toutes les reponses publiaient l'empreinte BCrypt des
 * mots de passe. Les trois defauts sont corriges ; les tests qui les constataient
 * decrivent desormais le garde-fou, et echouent si l'un d'eux saute.
 */
@DisplayName("API /admin/users")
class AdminUsersApiTest extends ApiTestBase {

    private static final String LISTE = "/admin/users";
    private static final String PAR_ID = "/admin/users/{id}";

    /**
     * Corps de creation ou de modification de compte.
     *
     * <p>{@code roleName} nul vaut « le role User », et non « aucun role » : au
     * moins un role est desormais exige, un compte sans habilitation ne pouvant
     * rien faire d'autre que se connecter.
     */
    private String compteJson(String username, String nom, String motDePasse, String roleName) throws Exception {
        Map<String, Object> corps = new java.util.LinkedHashMap<>();
        corps.put("username", username);
        corps.put("name", nom);
        corps.put("password", motDePasse);
        corps.put("role", List.of(Map.of("roleName", roleName == null ? "User" : roleName)));
        return json.writeValueAsString(corps);
    }

    @Nested
    @DisplayName("Matrice d'autorisation des routes de lecture")
    class Autorisations {

        @Test
        @DisplayName("GET liste : 401 sans jeton, 403 pour un adherent, 200 pour un admin")
        void listeReserveeALAdmin() throws Exception {
            mockMvc.perform(get(LISTE)).andExpect(status().isUnauthorized());

            mockMvc.perform(get(LISTE).header("Authorization", bearerAdherent()))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get(LISTE).header("Authorization", bearerAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }

        @Test
        @DisplayName("GET /{id} : 403 pour un adherent, 200 pour un admin, 404 sur inconnu")
        void consultationReserveeALAdmin() throws Exception {
            Integer id = fixtures.getA1().getUserId();

            mockMvc.perform(get(PAR_ID, id).header("Authorization", bearerAdherent()))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get(PAR_ID, id).header("Authorization", bearerAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value(id));

            mockMvc.perform(get(PAR_ID, 999_999).header("Authorization", bearerAdmin()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value("404"));
        }

        @Test
        @DisplayName("PUT : 403 pour un adherent, 200 pour un admin")
        void modificationReserveeALAdmin() throws Exception {
            Integer id = fixtures.getA1().getUserId();
            String corps = compteJson("qa-a1-renomme", "QA - A1 renomme", null, null);

            mockMvc.perform(put(PAR_ID, id).header("Authorization", bearerAdherent())
                            .contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put(PAR_ID, id).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("QA - A1 renomme"));
        }

        @Test
        @DisplayName("PUT ne modifie pas le mot de passe, comme documente")
        void motDePasseNonModifiableParPut() throws Exception {
            Integer id = fixtures.getA1().getUserId();
            String empreinteAvant = usersRepository.findById(id).orElseThrow().getPassword();

            mockMvc.perform(put(PAR_ID, id).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-a1", "QA - A1", "nouveau-mot-de-passe", null)))
                    .andExpect(status().isOk());

            assertThat(usersRepository.findById(id).orElseThrow().getPassword())
                    .isEqualTo(empreinteAvant);
        }

        @Test
        @DisplayName("Aucune reponse n'expose l'empreinte du mot de passe")
        void aucuneEmpreinteDansLesReponses() throws Exception {
            String jetonAdmin = bearerAdmin();
            Integer id = fixtures.getA1().getUserId();

            mockMvc.perform(get(LISTE).header("Authorization", jetonAdmin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].password").doesNotExist())
                    .andExpect(jsonPath("$[0].username").isString());

            mockMvc.perform(get(PAR_ID, id).header("Authorization", jetonAdmin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.password").doesNotExist());

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-sans-empreinte", "QA", "secret", "User")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.password").doesNotExist());
        }
    }

    @Nested
    @DisplayName("Creation de compte")
    class Creation {

        @Test
        @DisplayName("401 sans jeton")
        void sansJeton() throws Exception {
            mockMvc.perform(post(LISTE).contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-refuse", "QA", "secret", "User")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Le mot de passe est chiffre en BCrypt avant insertion")
        void motDePasseChiffre() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-nouveau", "QA - Nouveau", "secret-en-clair", "User")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.userId").isNumber());

            Users cree = usersRepository.findByUsername("qa-nouveau").orElseThrow();
            assertThat(cree.getPassword()).isNotEqualTo("secret-en-clair").startsWith("$2a$");
            assertThat(passwordEncoder.matches("secret-en-clair", cree.getPassword())).isTrue();
        }

        @Test
        @DisplayName("Le compte cree peut ensuite se connecter")
        void compteCreeUtilisable() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-connectable", "QA", "motdepasse-qa", "User")))
                    .andExpect(status().isCreated());

            mockMvc.perform(post("/authenticate").contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants("qa-connectable", "motdepasse-qa")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.jwtToken").isString());
        }

        /**
         * {@code Users.role} est en {@code CascadeType.ALL} : un {@code Role}
         * porteur d'un {@code roleId} arrive detache et Hibernate refuse de le
         * persister. Le corps « naturel » — celui qu'on recopie depuis une reponse
         * {@code GET /admin/users} — fait donc echouer la creation.
         */
        @Test
        @DisplayName("Un role avec roleId existant est accepte et rattache")
        void roleIdExistantAccepte() throws Exception {
            // bearerAdmin() cree le compte administrateur, et avec lui le role
            // Admin : le lire avant donnerait un Optional vide.
            String jetonAdmin = bearerAdmin();
            Integer roleIdExistant = roleRepository.findByRoleName(ROLE_ADMIN).orElseThrow().getRoleId();
            String corps = json.writeValueAsString(Map.of(
                    "username", "qa-role-par-id",
                    "name", "QA",
                    "password", "secret",
                    "role", List.of(Map.of("roleId", roleIdExistant, "roleName", ROLE_ADMIN))));

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.role[0].roleId").value(roleIdExistant));
        }

        /**
         * Le role decrit par son seul nom doit pointer sur la ligne existante.
         * Auparavant la cascade en inserait une nouvelle a chaque appel, et la
         * table {@code role} accumulait des « Admin » distincts.
         */
        @Test
        @DisplayName("Un role decrit par son nom reutilise la ligne existante")
        void roleParNomReutiliseLaLigne() throws Exception {
            // Le comptage se fait apres bearerAdmin(), qui cree le role Admin.
            String jetonAdmin = bearerAdmin();
            long rolesAvant = roleRepository.count();
            Integer roleAdminId = roleRepository.findByRoleName(ROLE_ADMIN).orElseThrow().getRoleId();

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-role-par-nom", "QA", "secret", ROLE_ADMIN)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.role[0].roleId").value(roleAdminId));

            assertThat(roleRepository.count())
                    .as("aucune ligne de role supplementaire")
                    .isEqualTo(rolesAvant);
        }

        @Test
        @DisplayName("400 sur un role inconnu, par nom comme par identifiant")
        void roleInconnuRefuse() throws Exception {
            String jetonAdmin = bearerAdmin();

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-role-invente", "QA", "secret", "Superviseur")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("Superviseur")));

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of(
                                    "username", "qa-role-id-invente",
                                    "name", "QA",
                                    "password", "secret",
                                    "role", List.of(Map.of("roleId", 999_999))))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("999999")));

            assertThat(usersRepository.findByUsername("qa-role-invente")).isEmpty();
        }
    }

    /**
     * Non-regression des deux failles critiques de la campagne du 27/08/2026.
     *
     * <p>Ces tests decrivaient auparavant le comportement vulnerable ; ils
     * decrivent desormais la correction. Chacun echoue si le garde-fou saute.
     */
    @Nested
    @DisplayName("Failles corrigees : non-regression")
    class NonRegression {

        /**
         * Le {@code @PreAuthorize("hasRole('Admin')")} de {@code POST /admin/users}
         * etait commente : n'importe quel compte authentifie creait un compte, et
         * rien n'empechait de lui donner le role Admin — escalade de privileges en
         * une requete.
         */
        @Test
        @DisplayName("Un adherent ne peut plus creer de compte administrateur")
        void escaladeDePrivilegesFermee() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdherent())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-escalade", "QA - Escalade", "secret", ROLE_ADMIN)))
                    .andExpect(status().isForbidden());

            // Et le compte n'a pas ete cree au passage.
            assertThat(usersRepository.findByUsername("qa-escalade")).isEmpty();
        }

        @Test
        @DisplayName("La creation reste possible sous jeton administrateur")
        void creationTouoursPossiblePourLAdmin() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-legitime", "QA - Legitime", "secret", "User")))
                    .andExpect(status().isCreated());
        }

        /**
         * Rien ne contraignait l'unicite de {@code username}, ni en base ni dans le
         * controleur. Le doublon cassait {@code findByUsername}, qui renvoie un
         * {@code Optional} : le compte homonyme devenait inconnectable, l'erreur
         * ressortant en 401 indiscernable d'un mot de passe faux.
         */
        @Test
        @DisplayName("Un doublon d'identifiant est refuse en 409")
        void doublonDIdentifiantRefuse() throws Exception {
            String jetonAdmin = bearerAdmin();

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson(ADMIN_USERNAME, "QA - Doublon", "autre-secret", null)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value("409"))
                    .andExpect(jsonPath("$.message").value(containsString(ADMIN_USERNAME)));

            assertThat(usersRepository.findAll().stream()
                    .filter(u -> ADMIN_USERNAME.equals(u.getUsername()))
                    .count()).isEqualTo(1);
        }

        @Test
        @DisplayName("Le compte vise reste connectable apres la tentative de doublon")
        void compteVisePreserve() throws Exception {
            String jetonAdmin = bearerAdmin();

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson(ADMIN_USERNAME, "QA - Doublon", "autre-secret", null)))
                    .andExpect(status().isConflict());

            mockMvc.perform(post("/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(ADMIN_USERNAME, ADMIN_USERNAME)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.jwtToken").isString());
        }

        /**
         * Le renommage etait le second vecteur du meme defaut : {@code PUT} posait
         * l'identifiant sans le moindre controle.
         */
        @Test
        @DisplayName("Renommer un compte vers un identifiant deja pris est refuse en 409")
        void renommageVersUnIdentifiantPris() throws Exception {
            String jetonAdmin = bearerAdmin();
            Integer idA1 = fixtures.getA1().getUserId();

            mockMvc.perform(put(PAR_ID, idA1).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson(ADMIN_USERNAME, "QA - Vol d'identite", null, null)))
                    .andExpect(status().isConflict());

            assertThat(usersRepository.findById(idA1).orElseThrow().getUsername())
                    .isEqualTo(ReservationTestFixtures.A1_USERNAME);
        }

        @Test
        @DisplayName("Renommer un compte vers son propre identifiant reste permis")
        void renommageVersSonPropreIdentifiant() throws Exception {
            Integer idA1 = fixtures.getA1().getUserId();

            mockMvc.perform(put(PAR_ID, idA1).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson(ReservationTestFixtures.A1_USERNAME,
                                    "QA - A1 renomme", null, null)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("QA - A1 renomme"));
        }

        @Test
        @DisplayName("400 sur un identifiant absent ou vide, a la creation comme au renommage")
        void identifiantObligatoire() throws Exception {
            String jetonAdmin = bearerAdmin();

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"QA\",\"password\":\"secret\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("username")));

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("   ", "QA", "secret", null)))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(put(PAR_ID, fixtures.getA1().getUserId())
                            .header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"QA\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("Validation du corps")
    class Validation {

        /**
         * {@code passwordEncoder.encode("")} ne leve pas : une chaine vide etait
         * chiffree et stockee comme un mot de passe ordinaire. Le compte
         * paraissait normal et son empreinte etait celle du vide.
         */
        @Test
        @DisplayName("400 quand le mot de passe est vide ou absent")
        void motDePasseObligatoire() throws Exception {
            String jetonAdmin = bearerAdmin();

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-sans-mot-de-passe", "QA", "", "User")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("password")));

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of(
                                    "username", "qa-sans-champ",
                                    "name", "QA",
                                    "role", List.of(Map.of("roleName", "User"))))))
                    .andExpect(status().isBadRequest());

            assertThat(usersRepository.findByUsername("qa-sans-mot-de-passe")).isEmpty();
            assertThat(usersRepository.findByUsername("qa-sans-champ")).isEmpty();
        }

        /**
         * Un compte sans role s'authentifie mais ne porte aucune autorite : toutes
         * les routes lui repondent 403. Le refuser a la creation evite de livrer
         * un compte inutilisable qui parait pourtant valide.
         */
        @Test
        @DisplayName("400 quand aucun role n'est fourni")
        void roleObligatoire() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of(
                                    "username", "qa-sans-role",
                                    "name", "QA",
                                    "password", "secret"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("role")));

            assertThat(usersRepository.findByUsername("qa-sans-role")).isEmpty();
        }
    }

    @Nested
    @DisplayName("PUT /{id}/password")
    class ChangementDeMotDePasse {

        private String motDePasseJson(String actuel, String nouveau) throws Exception {
            Map<String, Object> corps = new java.util.LinkedHashMap<>();
            corps.put("motDePasseActuel", actuel);
            corps.put("nouveauMotDePasse", nouveau);
            return json.writeValueAsString(corps);
        }

        @Test
        @DisplayName("Un administrateur change le mot de passe d'un tiers sans connaitre l'ancien")
        void adminChangeSansAncien() throws Exception {
            Integer idA1 = fixtures.getA1().getUserId();

            mockMvc.perform(put(PAR_ID + "/password", idA1).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(motDePasseJson(null, "nouveau-mot-de-passe")))
                    .andExpect(status().isNoContent());

            mockMvc.perform(post("/authenticate").contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(ReservationTestFixtures.A1_USERNAME, "nouveau-mot-de-passe")))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Un adherent change le sien en fournissant l'ancien")
        void adherentChangeLeSien() throws Exception {
            Integer idA1 = fixtures.getA1().getUserId();

            mockMvc.perform(put(PAR_ID + "/password", idA1).header("Authorization", bearerAdherent())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(motDePasseJson(ReservationTestFixtures.A1_USERNAME, "mon-nouveau-secret")))
                    .andExpect(status().isNoContent());

            mockMvc.perform(post("/authenticate").contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(ReservationTestFixtures.A1_USERNAME, "mon-nouveau-secret")))
                    .andExpect(status().isOk());
        }

        /**
         * Un jeton vole, ou un poste laisse ouvert, ne doit pas suffire a
         * verrouiller le compte de son proprietaire.
         */
        @Test
        @DisplayName("409 quand l'adherent se trompe de mot de passe actuel")
        void ancienMotDePasseVerifie() throws Exception {
            Integer idA1 = fixtures.getA1().getUserId();

            mockMvc.perform(put(PAR_ID + "/password", idA1).header("Authorization", bearerAdherent())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(motDePasseJson("ce-n-est-pas-le-bon", "peu-importe")))
                    .andExpect(status().isConflict());

            mockMvc.perform(post("/authenticate").contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(ReservationTestFixtures.A1_USERNAME,
                                    ReservationTestFixtures.A1_USERNAME)))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("403 quand un adherent vise le compte d'un autre")
        void compteDAutruiRefuse() throws Exception {
            mockMvc.perform(put(PAR_ID + "/password", fixtures.getA2().getUserId())
                            .header("Authorization", bearerAdherent())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(motDePasseJson(ReservationTestFixtures.A2_USERNAME, "vole")))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("400 quand le nouveau mot de passe est trop court")
        void nouveauMotDePasseTropCourt() throws Exception {
            mockMvc.perform(put(PAR_ID + "/password", fixtures.getA1().getUserId())
                            .header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(motDePasseJson(null, "ab")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("nouveauMotDePasse")));
        }
    }

    @Nested
    @DisplayName("DELETE /{id}")
    class Suppression {

        @Test
        @DisplayName("204, puis 404 a la relecture")
        void suppressionNominale() throws Exception {
            String jetonAdmin = bearerAdmin();
            Integer id = fixtures.getA2().getUserId();

            mockMvc.perform(delete(PAR_ID, id).header("Authorization", jetonAdmin))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get(PAR_ID, id).header("Authorization", jetonAdmin))
                    .andExpect(status().isNotFound());
            assertThat(usersRepository.findById(id)).isEmpty();
        }

        /**
         * A3 detient quatre livres : le supprimer ferait disparaitre du systeme
         * quatre exemplaires bel et bien sortis.
         */
        @Test
        @DisplayName("409 quand le compte detient encore un livre")
        void empruntEnCoursBloque() throws Exception {
            Integer idA3 = fixtures.getA3().getUserId();

            mockMvc.perform(delete(PAR_ID, idA3).header("Authorization", bearerAdmin()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString(ReservationTestFixtures.A3_USERNAME)));

            assertThat(usersRepository.findById(idA3)).isPresent();
        }

        @Test
        @DisplayName("409 quand le compte porte une reservation active")
        void reservationActiveBloque() throws Exception {
            String jetonAdmin = bearerAdmin();
            Integer idA1 = fixtures.getA1().getUserId();

            mockMvc.perform(post("/api/reservations").header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(), idA1)))
                    .andExpect(status().isCreated());

            mockMvc.perform(delete(PAR_ID, idA1).header("Authorization", jetonAdmin))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("reservation")));
        }

        /**
         * Se supprimer soi-meme ferait perdre la main sur l'application, et
         * peut-etre le dernier compte administrateur avec.
         */
        @Test
        @DisplayName("409 quand l'administrateur se supprime lui-meme")
        void autoSuppressionRefusee() throws Exception {
            String jetonAdmin = bearerAdmin();
            Integer idAdmin = usersRepository.findByUsername(ADMIN_USERNAME).orElseThrow().getUserId();

            mockMvc.perform(delete(PAR_ID, idAdmin).header("Authorization", jetonAdmin))
                    .andExpect(status().isConflict());

            assertThat(usersRepository.findByUsername(ADMIN_USERNAME)).isPresent();
        }

        @Test
        @DisplayName("403 pour un adherent, 404 sur un identifiant inconnu")
        void habilitationEtIdentifiantInconnu() throws Exception {
            mockMvc.perform(delete(PAR_ID, fixtures.getA2().getUserId())
                            .header("Authorization", bearerAdherent()))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete(PAR_ID, 999_999).header("Authorization", bearerAdmin()))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /admin/roles et GET /me")
    class RolesEtProfil {

        @Test
        @DisplayName("La liste des roles nomme Admin et User avec leurs identifiants")
        void listeDesRoles() throws Exception {
            String jetonAdmin = bearerAdmin();

            mockMvc.perform(get("/admin/roles").header("Authorization", jetonAdmin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[*].roleName", hasItems("Admin", "User")))
                    .andExpect(jsonPath("$[0].roleId").isNumber());
        }

        @Test
        @DisplayName("Un adherent peut lire la liste des roles, mais pas sans jeton")
        void listeDesRolesOuverteAuxAdherents() throws Exception {
            mockMvc.perform(get("/admin/roles").header("Authorization", bearerAdherent()))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/admin/roles")).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("GET /me renvoie le compte du porteur du jeton, sans son empreinte")
        void profilDeLAppelant() throws Exception {
            mockMvc.perform(get("/me").header("Authorization", bearerAdherent()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value(fixtures.getA1().getUserId()))
                    .andExpect(jsonPath("$.username").value(ReservationTestFixtures.A1_USERNAME))
                    .andExpect(jsonPath("$.role[0].roleName").value("User"))
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("GET /me repond 401 sans jeton")
        void profilSansJeton() throws Exception {
            mockMvc.perform(get("/me")).andExpect(status().isUnauthorized());
        }
    }
}
