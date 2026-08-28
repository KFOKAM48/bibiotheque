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
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Gestion des comptes {@code /admin/users}.
 *
 * <p>C'est le groupe le plus exposé du projet : {@code POST /admin/users} a son
 * {@code @PreAuthorize} commente, et {@code Users.username} n'a aucune contrainte
 * d'unicite. Les tests de la classe {@link Defauts} ne decrivent pas un
 * comportement souhaitable — ils constatent l'etat actuel et le figent, pour que
 * la correction soit un echec de test franc et localise.
 */
@DisplayName("API /admin/users")
class AdminUsersApiTest extends ApiTestBase {

    private static final String LISTE = "/admin/users";
    private static final String PAR_ID = "/admin/users/{id}";

    private String compteJson(String username, String nom, String motDePasse, String roleName) throws Exception {
        Map<String, Object> corps = new java.util.LinkedHashMap<>();
        corps.put("username", username);
        corps.put("name", nom);
        corps.put("password", motDePasse);
        if (roleName != null) {
            // Sans roleId, Hibernate insere un nouveau Role ; avec un roleId
            // existant il leve PersistentObjectException (Users.role est en
            // CascadeType.ALL). Voir le test roleIdExistantCasseLaCreation.
            corps.put("role", List.of(Map.of("roleName", roleName)));
        }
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
                    .andExpect(status().isOk())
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
                    .andExpect(status().isOk());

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
                    .andExpect(status().isOk())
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
                    .andExpect(status().isOk())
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
                    .andExpect(status().isOk());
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
    @DisplayName("Defauts constates")
    class Defauts {

        @Test
        @DisplayName("DEFAUT : la liste des comptes expose toutes les empreintes de mots de passe")
        void listeExposeLesEmpreintes() throws Exception {
            mockMvc.perform(get(LISTE).header("Authorization", bearerAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].password").value(startsWith("$2a$")));
        }

        @Test
        @DisplayName("DEFAUT : un compte sans mot de passe est accepte a la creation")
        void motDePasseAbsent() throws Exception {
            // passwordEncoder.encode(null) leverait ; c'est bien une chaine vide,
            // acceptee sans broncher, qui est chiffree et stockee.
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(compteJson("qa-sans-mot-de-passe", "QA", "", "User")))
                    .andExpect(status().isOk());

            assertThat(usersRepository.findByUsername("qa-sans-mot-de-passe")).isPresent();
        }
    }
}
