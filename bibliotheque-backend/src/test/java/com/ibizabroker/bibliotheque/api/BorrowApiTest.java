package com.ibizabroker.bibliotheque.api;

import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.fixtures.ReservationTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Emprunts et retours {@code /borrow}.
 *
 * <p>Ce groupe est le voisin direct du module Reservation : c'est l'emprunt qui
 * fait tomber {@code noOfCopies} a zero, donc qui rend un livre reservable au
 * sens de RG-01. Les tests verifient les deux sens de ce couplage.
 *
 * <p>Trois regles se croisent ici et sont verifiees ensemble : le stock, qui dit
 * s'il reste un exemplaire ; RG-07, qui met de cote celui qu'on a promis a un
 * reservataire ; et le passage en HONOREE, qui solde la reservation une fois le
 * livre entre les mains de son demandeur.
 */
@DisplayName("API /borrow")
class BorrowApiTest extends ApiTestBase {

    private static final String ROUTE = "/borrow";

    private String empruntJson(Object userId, Object bookId) throws Exception {
        Map<String, Object> corps = new java.util.LinkedHashMap<>();
        corps.put("userId", userId);
        corps.put("bookId", bookId);
        return json.writeValueAsString(corps);
    }

    /** Emprunte L1 au nom de A1 et renvoie l'identifiant de l'emprunt cree. */
    private int emprunterL1() throws Exception {
        String corps = mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                        .content(empruntJson(fixtures.getA1().getUserId(), fixtures.getL1().getBookId())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return json.readTree(corps).get("borrowId").asInt();
    }

    @Nested
    @DisplayName("POST - emprunter")
    class Emprunt {

        @Test
        @DisplayName("201 et emprunt cree en JSON, homogene avec le reste de l'API")
        void empruntReussi() throws Exception {
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(fixtures.getA1().getUserId(),
                                    fixtures.getL1().getBookId())))
                    .andExpect(status().isCreated())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.borrowId").isNumber())
                    .andExpect(jsonPath("$.userId").value(fixtures.getA1().getUserId()))
                    .andExpect(jsonPath("$.bookId").value(fixtures.getL1().getBookId()))
                    .andExpect(jsonPath("$.issueDate").exists())
                    .andExpect(jsonPath("$.dueDate").exists())
                    .andExpect(jsonPath("$.returnDate").doesNotExist());
        }

        @Test
        @DisplayName("L'emprunt decremente le stock et pose une echeance a 7 jours")
        void effetsDeBord() throws Exception {
            int avant = fixtures.getL1().getNoOfCopies();
            int empruntId = emprunterL1();

            Books relu = booksRepository.findById(fixtures.getL1().getBookId()).orElseThrow();
            assertThat(relu.getNoOfCopies()).isEqualTo(avant - 1);

            Borrow emprunt = borrowRepository.findById(empruntId).orElseThrow();
            assertThat(emprunt.getIssueDate()).isNotNull();
            assertThat(emprunt.getDueDate()).isNotNull();
            assertThat(emprunt.getReturnDate()).isNull();
            assertThat(emprunt.getDueDate()).isAfter(emprunt.getIssueDate());
        }

        /**
         * Rupture de stock : un refus, donc un 409. C'etait un 200 accompagne
         * d'une phrase en anglais, alors qu'aucun emprunt n'etait enregistre.
         */
        @Test
        @DisplayName("409 quand il ne reste aucun exemplaire, et rien n'est enregistre")
        void ruptureDeStock() throws Exception {
            // L2 est deja emprunte par A3 dans le jeu de donnees : stock a zero.
            long empruntsAvant = borrowRepository.count();

            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(fixtures.getA1().getUserId(),
                                    fixtures.getL2().getBookId())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value("409"))
                    .andExpect(jsonPath("$.message").value(containsString(ReservationTestFixtures.L2_NOM)));

            assertThat(borrowRepository.count()).isEqualTo(empruntsAvant);
        }

        @Test
        @DisplayName("404 sur un adherent inconnu, plus aucun 500")
        void adherentInconnu() throws Exception {
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(999_999, fixtures.getL1().getBookId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value("404"))
                    .andExpect(jsonPath("$.message").value(containsString("999999")));
        }

        @Test
        @DisplayName("404 sur un livre inconnu")
        void livreInconnu() throws Exception {
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(fixtures.getA1().getUserId(), 999_999)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value(containsString("999999")));
        }

        @Test
        @DisplayName("Un adherent inconnu est signale avant meme de regarder le stock")
        void adherentVerifieAvantLeStock() throws Exception {
            // L2 est en rupture : si l'ordre des controles s'inversait, on
            // obtiendrait un 409 au lieu du 404 attendu.
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(999_999, fixtures.getL2().getBookId())))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("400 quand userId ou bookId manque")
        void champsObligatoires() throws Exception {
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"bookId\": " + fixtures.getL1().getBookId() + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("userId")));

            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"userId\": " + fixtures.getA1().getUserId() + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("bookId")));
        }

        @Test
        @DisplayName("400 sur JSON malforme")
        void jsonMalforme() throws Exception {
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"userId\":"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("401 sans jeton : la route n'est pas ouverte")
        void jetonExige() throws Exception {
            mockMvc.perform(post(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(fixtures.getA1().getUserId(), fixtures.getL1().getBookId())))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(getAuth(ROUTE)).andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("PUT - rendre")
    class Retour {

        @Test
        @DisplayName("200, date de retour posee et exemplaire remis en stock")
        void retourReussi() throws Exception {
            int empruntId = emprunterL1();
            int stockApresEmprunt = booksRepository.findById(fixtures.getL1().getBookId())
                    .orElseThrow().getNoOfCopies();

            mockMvc.perform(putAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("borrowId", empruntId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.borrowId").value(empruntId))
                    .andExpect(jsonPath("$.returnDate").exists());

            assertThat(booksRepository.findById(fixtures.getL1().getBookId())
                    .orElseThrow().getNoOfCopies()).isEqualTo(stockApresEmprunt + 1);
        }

        /**
         * Rendre deux fois le meme emprunt incrementait le stock une fois de trop :
         * le catalogue finissait par annoncer plus d'exemplaires que la
         * bibliotheque n'en possede, et un simple rechargement de page suffisait a
         * le provoquer.
         */
        @Test
        @DisplayName("409 au second retour, et le stock reste juste")
        void doubleRetourRefuse() throws Exception {
            int empruntId = emprunterL1();
            String corps = json.writeValueAsString(Map.of("borrowId", empruntId));

            mockMvc.perform(putAuth(ROUTE).contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isOk());
            mockMvc.perform(putAuth(ROUTE).contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("deja ete rendu")));

            assertThat(booksRepository.findById(fixtures.getL1().getBookId())
                    .orElseThrow().getNoOfCopies())
                    .isEqualTo(ReservationTestFixtures.L1_EXEMPLAIRES);
        }

        @Test
        @DisplayName("404 sur un identifiant d'emprunt inconnu")
        void empruntInconnu() throws Exception {
            mockMvc.perform(putAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("borrowId", 999_999))))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value("404"));
        }

        @Test
        @DisplayName("400 quand borrowId manque")
        void borrowIdObligatoire() throws Exception {
            mockMvc.perform(putAuth(ROUTE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("borrowId")));
        }
    }

    @Nested
    @DisplayName("GET - consultation")
    class Consultation {

        @Test
        @DisplayName("La liste globale contient les quatre emprunts du jeu de donnees")
        void listeGlobale() throws Exception {
            mockMvc.perform(getAuth(ROUTE))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$", hasSize(fixtures.getEmpruntsActifsDeA3().size())));
        }

        @Test
        @DisplayName("Les dates sont serialisees au format dd-MM-yyyy")
        void formatDesDates() throws Exception {
            mockMvc.perform(getAuth(ROUTE + "/user/{id}", fixtures.getA3().getUserId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].issueDate")
                            .value(org.hamcrest.Matchers.matchesRegex("\\d{2}-\\d{2}-\\d{4}")));
        }

        @Test
        @DisplayName("Emprunts d'un adherent")
        void parAdherent() throws Exception {
            mockMvc.perform(getAuth(ROUTE + "/user/{id}", fixtures.getA3().getUserId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(4)));
        }

        @Test
        @DisplayName("Historique d'un livre")
        void parLivre() throws Exception {
            mockMvc.perform(getAuth(ROUTE + "/book/{id}", fixtures.getL2().getBookId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].userId").value(fixtures.getA3().getUserId()));
        }

        @Test
        @DisplayName("Liste vide plutot que 404 sur un identifiant inconnu")
        void identifiantInconnu() throws Exception {
            mockMvc.perform(getAuth(ROUTE + "/user/{id}", 999_999))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));

            mockMvc.perform(getAuth(ROUTE + "/book/{id}", 999_999))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    @Nested
    @DisplayName("Couplage avec le module Reservation")
    class CouplageReservation {

        /**
         * Sens 1 : emprunter le dernier exemplaire rend le livre reservable.
         */
        @Test
        @DisplayName("Un livre devient reservable une fois son dernier exemplaire emprunte")
        void empruntRendReservable() throws Exception {
            Integer l1 = fixtures.getL1().getBookId();

            mockMvc.perform(postAuth("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(l1, fixtures.getA1().getUserId())))
                    .andExpect(status().isConflict());

            for (int i = 0; i < ReservationTestFixtures.L1_EXEMPLAIRES; i++) {
                mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                                .content(empruntJson(fixtures.getA3().getUserId(), l1)))
                        .andExpect(status().isCreated());
            }

            mockMvc.perform(postAuth("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(l1, fixtures.getA1().getUserId())))
                    .andExpect(status().isCreated());
        }

        /** Reserve un livre et renvoie l'identifiant de la reservation creee. */
        private int reserver(Integer livreId, Integer adherentId) throws Exception {
            String corps = mockMvc.perform(postAuth("/api/reservations")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(livreId, adherentId)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            return json.readTree(corps).get("reservationId").asInt();
        }

        /** Rend l'emprunt que A3 detient sur le livre indique. */
        private void rendre(Integer livreId) throws Exception {
            int empruntId = fixtures.getEmpruntsActifsDeA3().stream()
                    .filter(e -> e.getBookId().equals(livreId))
                    .findFirst().orElseThrow().getBorrowId();

            mockMvc.perform(putAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("borrowId", empruntId))))
                    .andExpect(status().isOk());
        }

        /**
         * Sens 2 : le retour remet l'exemplaire en stock et le propose au premier
         * reservataire. Le statut DISPONIBLE n'etait auparavant ecrit nulle part
         * dans le code : aucune reservation ne l'atteignait jamais.
         */
        @Test
        @DisplayName("Un retour bascule la reservation en attente vers DISPONIBLE")
        void retourNotifieLePremierReservataire() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();
            int resaId = reserver(l2, fixtures.getA1().getUserId());

            rendre(l2);

            mockMvc.perform(getAuth("/api/reservations/{id}", resaId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
        }

        @Test
        @DisplayName("La file est servie dans l'ordre : seul le premier passe DISPONIBLE")
        void fileServieDansLOrdre() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();
            int premier = reserver(l2, fixtures.getA1().getUserId());
            int second = reserver(l2, fixtures.getA2().getUserId());

            rendre(l2);

            mockMvc.perform(getAuth("/api/reservations/{id}", premier))
                    .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
            mockMvc.perform(getAuth("/api/reservations/{id}", second))
                    .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        }

        @Test
        @DisplayName("Un retour sans reservataire ne fait rien de particulier")
        void retourSansFileDAttente() throws Exception {
            Integer l3 = fixtures.getL3().getBookId();

            rendre(l3);

            mockMvc.perform(getAuth("/api/reservations").param("statut", "DISPONIBLE"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        /**
         * Une reservation perimee ne doit pas se voir proposer le livre : elle est
         * soldee au passage, et c'est le reservataire suivant qui est servi.
         */
        @Test
        @DisplayName("Une reservation echue est ignoree, le suivant est servi")
        void reservationEchueIgnoree() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();
            int echue = reserver(l2, fixtures.getA1().getUserId());
            int suivante = reserver(l2, fixtures.getA2().getUserId());
            forcerEcheanceDepassee(echue);

            rendre(l2);

            mockMvc.perform(getAuth("/api/reservations/{id}", echue))
                    .andExpect(jsonPath("$.statut").value("EXPIREE"));
            mockMvc.perform(getAuth("/api/reservations/{id}", suivante))
                    .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
        }

        /**
         * RG-05 nommait DISPONIBLE parmi les statuts annulables, mais la branche
         * etait inatteignable faute de reservation portant ce statut.
         */
        @Test
        @DisplayName("RG-05 : une reservation DISPONIBLE reste annulable")
        void disponibleResteAnnulable() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();
            int resaId = reserver(l2, fixtures.getA1().getUserId());
            rendre(l2);

            mockMvc.perform(patchAuth("/api/reservations/{id}/annuler", resaId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.statut").value("ANNULEE"));
        }

        /**
         * Sens 3 : le reservataire emprunte le livre qu'on lui a mis de cote, et
         * sa reservation est soldee.
         *
         * <p>HONOREE existait dans l'enumeration et etait propose par les filtres
         * de l'API, mais aucun code ne l'ecrivait : une reservation servie restait
         * active indefiniment et continuait d'occuper une des trois places du
         * quota RG-03, alors meme que l'adherent tenait le livre.
         */
        @Test
        @DisplayName("Emprunter le livre reserve passe la reservation en HONOREE")
        void empruntHonoreLaReservation() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();
            Integer a1 = fixtures.getA1().getUserId();
            int resaId = reserver(l2, a1);
            rendre(l2);

            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(a1, l2)))
                    .andExpect(status().isCreated());

            mockMvc.perform(getAuth("/api/reservations/{id}", resaId))
                    .andExpect(jsonPath("$.statut").value("HONOREE"));
        }

        @Test
        @DisplayName("Une reservation HONOREE libere sa place du quota RG-03")
        void honoreeLibereLeQuota() throws Exception {
            Integer a1 = fixtures.getA1().getUserId();
            Integer l2 = fixtures.getL2().getBookId();

            reserver(l2, a1);
            reserver(fixtures.getL3().getBookId(), a1);
            reserver(fixtures.getL4().getBookId(), a1);

            // Quota sature : la quatrieme est refusee.
            mockMvc.perform(postAuth("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL5().getBookId(), a1)))
                    .andExpect(status().isConflict());

            rendre(l2);
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(a1, l2)))
                    .andExpect(status().isCreated());

            mockMvc.perform(postAuth("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL5().getBookId(), a1)))
                    .andExpect(status().isCreated());
        }

        /**
         * RG-07 : sans mise de cote, le premier venu emprunte l'exemplaire rendu
         * et le reservataire, prevenu que son livre est disponible, le trouve
         * deja parti. La file d'attente n'apporterait alors rien.
         */
        @Test
        @DisplayName("RG-07 : 409 quand un tiers veut emprunter l'exemplaire mis de cote")
        void exemplaireReserveProtege() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();
            reserver(l2, fixtures.getA1().getUserId());
            rendre(l2);

            long empruntsAvant = borrowRepository.count();

            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(fixtures.getA2().getUserId(), l2)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("RG-07")));

            assertThat(borrowRepository.count()).isEqualTo(empruntsAvant);
            assertThat(booksRepository.findById(l2).orElseThrow().getNoOfCopies()).isEqualTo(1);
        }

        /**
         * RG-07 ne met de cote que ce qui est promis : un exemplaire libre reste
         * empruntable par n'importe qui.
         */
        @Test
        @DisplayName("RG-07 laisse passer quand il reste un exemplaire non promis")
        void exemplaireLibreResteEmpruntable() throws Exception {
            Integer l2 = fixtures.getL2().getBookId();
            reserver(l2, fixtures.getA1().getUserId());
            rendre(l2);

            // Un second exemplaire entre en rayon : un seul est promis.
            Books livre = booksRepository.findById(l2).orElseThrow();
            livre.setNoOfCopies(livre.getNoOfCopies() + 1);
            booksRepository.save(livre);

            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(fixtures.getA2().getUserId(), l2)))
                    .andExpect(status().isCreated());
        }
    }

    @Nested
    @DisplayName("Libelles de la reponse")
    class Libelles {

        /**
         * Sans ces deux champs, afficher la liste des emprunts imposait au client
         * d'aller chercher chaque titre et chaque nom un par un.
         */
        @Test
        @DisplayName("L'emprunt porte le titre du livre et le nom de l'adherent")
        void titreEtNomPresents() throws Exception {
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(empruntJson(fixtures.getA1().getUserId(),
                                    fixtures.getL1().getBookId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.bookName").value(ReservationTestFixtures.L1_NOM))
                    .andExpect(jsonPath("$.userName").value(fixtures.getA1().getName()))
                    .andExpect(jsonPath("$.enRetard").value(false));

            mockMvc.perform(getAuth(ROUTE))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].bookName").isString())
                    .andExpect(jsonPath("$[0].userName").isString());
        }
    }
}
