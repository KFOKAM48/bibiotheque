package com.ibizabroker.bibliotheque.api;

import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.fixtures.ReservationTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Catalogue {@code /admin/books}.
 *
 * <p>L'enjeu principal de ce groupe est la matrice d'autorisation : les deux
 * routes de lecture sont ouvertes a tout compte authentifie, les trois routes
 * d'ecriture exigent le role Admin via {@code @PreAuthorize}. Chaque operation
 * est donc jouee trois fois — sans jeton, avec un jeton d'adherent, avec un jeton
 * d'administrateur — parce qu'un 401 et un 403 ne se confondent pas et qu'un
 * oubli de {@code @PreAuthorize} ne se voit sur aucun autre test.
 */
@DisplayName("API /admin/books")
class BooksApiTest extends ApiTestBase {

    private static final String LISTE = "/admin/books";
    private static final String PAR_ID = "/admin/books/{id}";

    private String livreJson(String titre, String auteur, String genre, Integer exemplaires) throws Exception {
        java.util.Map<String, Object> corps = new java.util.LinkedHashMap<>();
        corps.put("bookName", titre);
        corps.put("bookAuthor", auteur);
        corps.put("bookGenre", genre);
        corps.put("noOfCopies", exemplaires);
        return json.writeValueAsString(corps);
    }

    @Nested
    @DisplayName("Matrice d'autorisation")
    class Autorisations {

        @Test
        @DisplayName("GET liste : 401 sans jeton")
        void listeSansJeton() throws Exception {
            mockMvc.perform(get(LISTE)).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("GET liste : 200 avec un simple adherent")
        void listeOuverteAuxAdherents() throws Exception {
            mockMvc.perform(get(LISTE).header("Authorization", bearerAdherent()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(5)));
        }

        /**
         * La consultation unitaire exigeait le role Admin alors que la liste, qui
         * renvoie exactement les memes champs pour tous les livres, ne l'exigeait
         * pas : un adherent lisait le livre complet par GET /admin/books et se
         * heurtait a un 403 sur GET /admin/books/{id}. Les deux routes sont
         * desormais alignees.
         */
        @Test
        @DisplayName("GET /{id} : 200 pour un adherent comme pour un admin, 401 sans jeton")
        void consultationOuverteAuxAdherents() throws Exception {
            Integer id = fixtures.getL1().getBookId();

            mockMvc.perform(get(PAR_ID, id)).andExpect(status().isUnauthorized());

            mockMvc.perform(get(PAR_ID, id).header("Authorization", bearerAdherent()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.bookId").value(id));

            mockMvc.perform(get(PAR_ID, id).header("Authorization", bearerAdmin()))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("POST : 401 sans jeton, 403 pour un adherent")
        void creationReserveeALAdmin() throws Exception {
            String corps = livreJson("QA - Livre refuse", "QA", "Test", 1);

            mockMvc.perform(post(LISTE).contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(post(LISTE).header("Authorization", bearerAdherent())
                            .contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("PUT et DELETE : 403 pour un adherent")
        void modificationEtSuppressionReserveesALAdmin() throws Exception {
            Integer id = fixtures.getL1().getBookId();
            String jetonAdherent = bearerAdherent();

            mockMvc.perform(put(PAR_ID, id).header("Authorization", jetonAdherent)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Renomme", "QA", "Test", 1)))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete(PAR_ID, id).header("Authorization", jetonAdherent))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("CRUD sous jeton administrateur")
    class Crud {

        @Test
        @DisplayName("POST : 201 et identifiant genere")
        void creation() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Les Soleils des independances",
                                    "Ahmadou Kourouma", "Roman", 4)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.bookId").isNumber())
                    .andExpect(jsonPath("$.bookName").value("QA - Les Soleils des independances"))
                    .andExpect(jsonPath("$.noOfCopies").value(4));
        }

        @Test
        @DisplayName("PUT : 200 et champs effectivement remplaces")
        void modification() throws Exception {
            Integer id = fixtures.getL1().getBookId();

            mockMvc.perform(put(PAR_ID, id).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Titre revise", "QA - Auteur revise", "Essai", 9)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.bookId").value(id))
                    .andExpect(jsonPath("$.bookName").value("QA - Titre revise"))
                    .andExpect(jsonPath("$.noOfCopies").value(9));

            Books relu = booksRepository.findById(id).orElseThrow();
            assertThat(relu.getBookAuthor()).isEqualTo("QA - Auteur revise");
        }

        @Test
        @DisplayName("DELETE : 200 avec {\"deleted\": true}, et non 204")
        void suppression() throws Exception {
            String jetonAdmin = bearerAdmin();
            String corps = mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Livre jetable", "QA", "Test", 1)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            int id = json.readTree(corps).get("bookId").asInt();

            mockMvc.perform(delete(PAR_ID, id).header("Authorization", jetonAdmin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));

            mockMvc.perform(get(PAR_ID, id).header("Authorization", jetonAdmin))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("404 sur identifiant inexistant en GET, PUT et DELETE")
        void identifiantInexistant() throws Exception {
            String jetonAdmin = bearerAdmin();

            mockMvc.perform(get(PAR_ID, 999_999).header("Authorization", jetonAdmin))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value("404"));

            mockMvc.perform(put(PAR_ID, 999_999).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA", "QA", "QA", 1)))
                    .andExpect(status().isNotFound());

            mockMvc.perform(delete(PAR_ID, 999_999).header("Authorization", jetonAdmin))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("400 sur identifiant non numerique")
        void identifiantNonNumerique() throws Exception {
            mockMvc.perform(get("/admin/books/abc").header("Authorization", bearerAdmin()))
                    .andExpect(status().isBadRequest());
        }
    }

    /**
     * La suppression ne verifiait aucune dependance. Une reservation subsistante
     * violait {@code fk_reservation_book} et ressortait en 500 ; un emprunt, lui,
     * ne genait rien — {@code borrow} n'avait alors aucune cle etrangere — et
     * laissait un historique pointant vers un livre disparu.
     *
     * <p>La regle est desormais explicite : ce qui est en cours bloque, ce qui est
     * solde part avec le livre.
     */
    @Nested
    @DisplayName("Suppression d'un livre encore reference")
    class SuppressionBloquee {

        @Test
        @DisplayName("409 quand une reservation porte encore sur le livre")
        void livreReserve() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();

            mockMvc.perform(postAuth("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(l2, fixtures.getA1().getUserId())))
                    .andExpect(status().isCreated());

            mockMvc.perform(delete(PAR_ID, l2).header("Authorization", bearerAdmin()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value("409"))
                    .andExpect(jsonPath("$.message").value(containsString("reservation")));

            assertThat(booksRepository.findById(l2)).isPresent();
        }

        @Test
        @DisplayName("409 quand un adherent detient encore le livre")
        void livreEmprunteEnCours() throws Exception {
            // L3 est emprunte et non rendu par A3, et n'a aucune reservation.
            Integer l3 = fixtures.getL3().getBookId();

            mockMvc.perform(delete(PAR_ID, l3).header("Authorization", bearerAdmin()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("emprunt")));

            assertThat(booksRepository.findById(l3)).isPresent();
        }

        /**
         * Un emprunt clos ne bloque pas : bloquer sur l'historique rendrait
         * indelebile tout livre ayant un jour ete emprunte. La ligne d'historique
         * part avec le livre — depuis la migration V4 elle le reference par cle
         * etrangere, la laisser en place rendrait la suppression impossible.
         */
        @Test
        @DisplayName("Un emprunt deja rendu ne bloque pas la suppression, et disparait avec le livre")
        void empruntRenduNeBloquePas() throws Exception {
            String jetonAdmin = bearerAdmin();
            Integer l3 = fixtures.getL3().getBookId();
            int empruntId = fixtures.getEmpruntsActifsDeA3().stream()
                    .filter(e -> e.getBookId().equals(l3))
                    .findFirst().orElseThrow().getBorrowId();

            mockMvc.perform(putAuth("/borrow").contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(java.util.Map.of("borrowId", empruntId))))
                    .andExpect(status().isOk());

            mockMvc.perform(delete(PAR_ID, l3).header("Authorization", jetonAdmin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));

            assertThat(borrowRepository.findByBookId(l3)).isEmpty();
        }

        @Test
        @DisplayName("La suppression redevient possible une fois la reservation retiree")
        void suppressionApresLiberation() throws Exception {
            String jetonAdmin = bearerAdmin();
            String corps = mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Livre a liberer", "QA", "Test", 0)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            int livreId = json.readTree(corps).get("bookId").asInt();

            String resa = mockMvc.perform(postAuth("/api/reservations")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(livreId, fixtures.getA1().getUserId())))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            int resaId = json.readTree(resa).get("reservationId").asInt();

            mockMvc.perform(delete(PAR_ID, livreId).header("Authorization", jetonAdmin))
                    .andExpect(status().isConflict());

            mockMvc.perform(deleteAuth("/api/reservations/{id}", resaId))
                    .andExpect(status().isNoContent());

            mockMvc.perform(delete(PAR_ID, livreId).header("Authorization", jetonAdmin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));
        }
    }

    @Nested
    @DisplayName("Validation du corps")
    class Validation {

        /**
         * RG-01 juge un livre reservable a {@code noOfCopies <= 0} : un stock
         * negatif accepte en base rendait reservable un livre dont le catalogue
         * affichait « -5 exemplaires », et l'incoherence se propageait jusqu'au
         * module Reservation.
         */
        @Test
        @DisplayName("400 sur un nombre d'exemplaires negatif")
        void exemplairesNegatifs() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Stock negatif", "QA", "Test", -5)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("noOfCopies")));

            assertThat(booksRepository.findAll())
                    .noneMatch(livre -> "QA - Stock negatif".equals(livre.getBookName()));
        }

        @Test
        @DisplayName("Zero exemplaire reste accepte : c'est un livre indisponible, pas une erreur")
        void stockNulAccepte() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Tous sortis", "QA", "Test", 0)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.noOfCopies").value(0));
        }

        @Test
        @DisplayName("400 sur un corps vide : titre, auteur et exemplaires sont obligatoires")
        void champsVides() throws Exception {
            String jetonAdmin = bearerAdmin();
            long livresAvant = booksRepository.count();

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("bookName")));

            mockMvc.perform(post(LISTE).header("Authorization", jetonAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("   ", "   ", "Test", 1)))
                    .andExpect(status().isBadRequest());

            assertThat(booksRepository.count()).isEqualTo(livresAvant);
        }

        @Test
        @DisplayName("La modification est validee comme la creation")
        void validationEnModification() throws Exception {
            mockMvc.perform(put(PAR_ID, fixtures.getL1().getBookId())
                            .header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(livreJson("QA - Titre", "QA", "Test", -1)))
                    .andExpect(status().isBadRequest());

            assertThat(booksRepository.findById(fixtures.getL1().getBookId()).orElseThrow()
                    .getNoOfCopies()).isEqualTo(ReservationTestFixtures.L1_EXEMPLAIRES);
        }

        @Test
        @DisplayName("400 sur JSON malforme")
        void jsonMalforme() throws Exception {
            mockMvc.perform(post(LISTE).header("Authorization", bearerAdmin())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"bookName\":"))
                    .andExpect(status().isBadRequest());
        }
    }
}
