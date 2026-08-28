package com.ibizabroker.bibliotheque.api;

import com.ibizabroker.bibliotheque.fixtures.ReservationTestFixtures;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * POST /authenticate et le cycle de vie du jeton qui en sort.
 *
 * <p>Les cas d'echec sont volontairement joues sur des comptes reels du jeu de
 * donnees : distinguer « mot de passe faux » de « compte inexistant » n'a de sens
 * que si les deux existent cote base.
 */
@DisplayName("API /authenticate")
class AuthenticationApiTest extends ApiTestBase {

    private static final String ROUTE = "/authenticate";

    /** Route protegee servant de banc d'essai aux jetons obtenus. */
    private static final String ROUTE_PROTEGEE = "/admin/books";

    private String a1() {
        return ReservationTestFixtures.A1_USERNAME;
    }

    @Nested
    @DisplayName("Cas nominal")
    class Succes {

        @Test
        @DisplayName("200 et jeton JWT exploitable")
        void connexionReussie() throws Exception {
            String corps = mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1(), a1())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.jwtToken").isString())
                    .andExpect(jsonPath("$.user.username").value(a1()))
                    .andExpect(jsonPath("$.user.role[0].roleName").value("User"))
                    .andReturn().getResponse().getContentAsString();

            String jeton = json.readTree(corps).get("jwtToken").asText();
            assertThat(jeton).isNotBlank();
            // Un JWT compact fait exactement trois segments separes par un point.
            assertThat(jeton.split("\\.")).hasSize(3);
        }

        @Test
        @DisplayName("Le jeton obtenu ouvre effectivement une route protegee")
        void jetonUtilisable() throws Exception {
            mockMvc.perform(get(ROUTE_PROTEGEE).header("Authorization", bearer(a1(), a1())))
                    .andExpect(status().isOk());
        }

        /**
         * Defaut constate, fige ici pour qu'il ne passe pas inapercu : la reponse
         * embarque l'entite {@code Users} telle quelle, donc l'empreinte BCrypt du
         * mot de passe. Le jour ou un DTO la retire, ce test echoue et signale
         * qu'il faut le mettre a jour — c'est le but.
         */
        @Test
        @DisplayName("DEFAUT : la reponse expose l'empreinte du mot de passe")
        void reponseExposeLeHash() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1(), a1())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user.password").exists())
                    .andExpect(jsonPath("$.user.password").value(
                            org.hamcrest.Matchers.startsWith("$2a$")));
        }
    }

    @Nested
    @DisplayName("Identifiants refuses")
    class Echecs {

        @Test
        @DisplayName("401 sur mot de passe incorrect")
        void motDePasseIncorrect() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1(), "mauvais-mot-de-passe")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 sur compte inexistant")
        void compteInexistant() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants("compte-qui-nexiste-pas", "peu-importe")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 : l'identifiant est sensible a la casse")
        void casseSensible() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1().toUpperCase(), a1())))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 sur mot de passe vide")
        void motDePasseVide() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1(), "")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("400 sur JSON malforme")
        void jsonMalforme() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("415 sans Content-Type JSON")
        void contentTypeInvalide() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.TEXT_PLAIN)
                            .content(identifiants(a1(), a1())))
                    .andExpect(status().isUnsupportedMediaType());
        }

        /**
         * L'implementation enveloppe {@code BadCredentialsException} dans un
         * {@code new Exception("INVALID_CREDENTIALS")}. Le filtre de securite
         * deroule la chaine de causes, retrouve l'exception d'authentification et
         * rend la main a l'entry point : le client recoit un 401 generique, et le
         * libelle INVALID_CREDENTIALS annonce par la documentation OpenAPI
         * n'apparait jamais dans le corps.
         */
        @Test
        @DisplayName("ECART DOC : le corps du 401 ne contient pas INVALID_CREDENTIALS")
        void libelleAbsentDuCorps() throws Exception {
            String corps = mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1(), "mauvais")))
                    .andExpect(status().isUnauthorized())
                    .andReturn().getResponse().getContentAsString();

            assertThat(corps).doesNotContain("INVALID_CREDENTIALS");
        }
    }

    @Nested
    @DisplayName("Validation du jeton par les routes protegees")
    class ValiditeDuJeton {

        @Test
        @DisplayName("401 sans en-tete Authorization")
        void sansJeton() throws Exception {
            mockMvc.perform(get(ROUTE_PROTEGEE))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 sur un jeton qui n'est pas un JWT")
        void jetonIllisible() throws Exception {
            mockMvc.perform(get(ROUTE_PROTEGEE).header("Authorization", "Bearer pas.un.jeton"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 sur un JWT tronque")
        void jetonTronque() throws Exception {
            String jeton = jeton(a1(), a1());
            mockMvc.perform(get(ROUTE_PROTEGEE)
                            .header("Authorization", "Bearer " + jeton.substring(0, jeton.length() - 5)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 quand le schema n'est pas Bearer")
        void schemaInvalide() throws Exception {
            mockMvc.perform(get(ROUTE_PROTEGEE).header("Authorization", "Basic " + jeton(a1(), a1())))
                    .andExpect(status().isUnauthorized());
        }

        /**
         * Un jeton parfaitement forme, mais signe avec une autre cle, doit etre
         * rejete : c'est la verification de signature, pas la seule forme, qui
         * fait foi.
         */
        @Test
        @DisplayName("401 sur un JWT signe avec une autre cle")
        void signatureEtrangere() throws Exception {
            JwtUtil emetteurPirate = new JwtUtil(
                    "cle-forgee-par-un-tiers-de-longueur-suffisante-pour-hs512-64-octets-minimum", 3600);
            UserDetails identite = new User(a1(), "", List.of());
            String jetonForge = emetteurPirate.generateToken(identite);

            mockMvc.perform(get(ROUTE_PROTEGEE).header("Authorization", "Bearer " + jetonForge))
                    .andExpect(status().isUnauthorized());
        }

        /**
         * Jeton signe par la bonne cle mais deja expire : la validite est relue a
         * chaque requete, pas seulement a l'emission.
         */
        @Test
        @DisplayName("401 sur un JWT expire")
        void jetonExpire() throws Exception {
            JwtUtil emetteurExpire = new JwtUtil(
                    "cle-de-test-uniquement-de-longueur-suffisante-pour-hs512-au-moins-64-octets", -60);
            UserDetails identite = new User(a1(), "", List.of());
            String jetonPerime = emetteurExpire.generateToken(identite);

            mockMvc.perform(get(ROUTE_PROTEGEE).header("Authorization", "Bearer " + jetonPerime))
                    .andExpect(status().isUnauthorized());
        }
    }
}
