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
         * Non-regression d'un defaut corrige : la reponse
         * publiait l'entite {@code Users} telle quelle, empreinte BCrypt du mot de
         * passe comprise : chaque connexion renvoyait au navigateur de quoi
         * attaquer le mot de passe hors ligne, sans limite de tentatives et sans
         * laisser de trace cote serveur. La reponse passe desormais par un DTO.
         */
        @Test
        @DisplayName("La reponse n'expose pas l'empreinte du mot de passe")
        void reponseSansEmpreinte() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1(), a1())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user.password").doesNotExist())
                    .andExpect(jsonPath("$.user.username").value(a1()))
                    .andExpect(jsonPath("$.user.role[0].roleName").value("User"));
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
         * L'implementation enveloppait {@code BadCredentialsException} dans un
         * {@code new Exception("INVALID_CREDENTIALS")}. Le filtre de securite
         * deroulait la chaine de causes, retrouvait l'exception d'authentification
         * et rendait la main a l'entry point : le client recevait un 401 sans
         * corps, et le libelle INVALID_CREDENTIALS annonce par la documentation
         * OpenAPI n'apparaissait jamais. Le service leve maintenant une
         * BadCredentialsException que le gestionnaire global traduit lui-meme.
         */
        @Test
        @DisplayName("Le corps du 401 porte le libelle INVALID_CREDENTIALS")
        void libellePresentDansLeCorps() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants(a1(), "mauvais")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value("401"))
                    .andExpect(jsonPath("$.message").value("INVALID_CREDENTIALS"));
        }

        /**
         * Le meme libelle sert pour un compte inexistant : distinguer les deux
         * dirait a un attaquant quels identifiants existent.
         */
        @Test
        @DisplayName("Un compte inexistant rend le meme libelle qu'un mot de passe faux")
        void libelleIndiscernable() throws Exception {
            mockMvc.perform(post(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(identifiants("qa-compte-jamais-cree", "peu-importe")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("INVALID_CREDENTIALS"));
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
