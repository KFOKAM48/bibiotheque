package com.ibizabroker.bibliotheque.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.ReservationStatut;
import com.ibizabroker.bibliotheque.fixtures.ReservationTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Duration;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Couche web du module Reservation : codes HTTP, forme du JSON et traduction des
 * regles de gestion en statuts.
 *
 * <p>Complementaire de {@code ReservationServiceTest}, qui verifie les memes
 * regles au niveau service, en Java, sans passer par HTTP. Ce qui se joue ici et
 * nulle part ailleurs : le mapping exception -> statut de
 * {@code GlobalExceptionHandler}, la deserialisation du corps, la conversion des
 * parametres de requete, et la structure exacte du DTO renvoye.
 */
@DisplayName("API /api/reservations")
class ReservationApiTest extends ApiTestBase {

    private static final String ROUTE = "/api/reservations";

    /** RG-04 : ecart attendu entre dateReservation et dateExpiration. */
    private static final Duration VALIDITE = Duration.ofDays(7);

    /**
     * Tolerance sur RG-04. Les deux dates sont posees par le serveur a quelques
     * millisecondes d'intervalle ; comparer a la journee pres serait faux des que
     * le test tourne a cheval sur un changement d'heure.
     */
    private static final Duration TOLERANCE = Duration.ofSeconds(10);

    // ---------------------------------------------------------------- outils

    /** Cree une reservation et renvoie son identifiant. */
    private int reserver(Books livre, Integer adherentId) throws Exception {
        String corps = mockMvc.perform(postAuth(ROUTE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(demandeDeReservation(livre.getBookId(), adherentId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(corps).get("reservationId").asInt();
    }

    /** Lit une date du DTO quel que soit son format de serialisation. */
    private Date date(JsonNode reponse, String champ) throws Exception {
        return json.treeToValue(reponse.get(champ), Date.class);
    }

    // ----------------------------------------------------------- happy path

    @Nested
    @DisplayName("POST - cas nominal")
    class Creation {

        @Test
        @DisplayName("201 et DTO complet pour un livre indisponible")
        void creationReussie() throws Exception {
            Books l2 = fixtures.getL2();

            String corps = mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(l2.getBookId(), fixtures.getA1().getUserId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.reservationId").isNumber())
                    .andExpect(jsonPath("$.livreId").value(l2.getBookId()))
                    .andExpect(jsonPath("$.livreNom").value(ReservationTestFixtures.L2_NOM))
                    .andExpect(jsonPath("$.adherentId").value(fixtures.getA1().getUserId()))
                    .andExpect(jsonPath("$.adherentNom").value(fixtures.getA1().getName()))
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.EN_ATTENTE.name()))
                    .andExpect(jsonPath("$.dateReservation").exists())
                    .andExpect(jsonPath("$.dateExpiration").exists())
                    .andReturn().getResponse().getContentAsString();

            // Le DTO ne doit pas laisser fuiter les entites completes : ni le
            // livre, ni l'adherent (et donc son mot de passe) ne sont imbriques.
            JsonNode reponse = json.readTree(corps);
            assertThat(reponse.has("livre")).isFalse();
            assertThat(reponse.has("adherent")).isFalse();
            assertThat(corps).doesNotContain("password");
        }

        @Test
        @DisplayName("Le statut initial est EN_ATTENTE, jamais celui demande par le client")
        void leClientNeChoisitPasLeStatut() throws Exception {
            String corpsInjecte = """
                    {"livreId": %d, "adherentId": %d, "statut": "HONOREE"}
                    """.formatted(fixtures.getL2().getBookId(), fixtures.getA1().getUserId());

            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpsInjecte))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.EN_ATTENTE.name()));
        }

        @Test
        @DisplayName("RG-04 : dateExpiration vaut dateReservation + 7 jours")
        void expirationASeptJours() throws Exception {
            String corps = mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA1().getUserId())))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            JsonNode reponse = json.readTree(corps);
            Duration ecart = Duration.between(
                    date(reponse, "dateReservation").toInstant(),
                    date(reponse, "dateExpiration").toInstant());

            assertThat(ecart).isCloseTo(VALIDITE, TOLERANCE);
        }
    }

    // ------------------------------------------------------------ 400 / 404

    @Nested
    @DisplayName("POST - requetes invalides")
    class RequetesInvalides {

        @Test
        @DisplayName("400 quand livreId manque, avec le champ fautif dans le message")
        void livreIdManquant() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(null, fixtures.getA1().getUserId())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value("400"))
                    .andExpect(jsonPath("$.message").value(containsString("livreId")));
        }

        @Test
        @DisplayName("400 quand adherentId manque")
        void adherentIdManquant() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(), null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value("400"))
                    .andExpect(jsonPath("$.message").value(containsString("adherentId")));
        }

        @Test
        @DisplayName("400 sur un corps vide : livreId est signale en premier")
        void corpsVide() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("livreId")));
        }

        @Test
        @DisplayName("400 sur un JSON malforme")
        void jsonMalforme() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"livreId\":"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 quand livreId n'est pas un entier")
        void livreIdNonNumerique() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"livreId\": \"abc\", \"adherentId\": 1}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("415 quand le Content-Type n'est pas du JSON")
        void contentTypeAbsent() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.TEXT_PLAIN)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA1().getUserId())))
                    .andExpect(status().isUnsupportedMediaType());
        }

        @Test
        @DisplayName("404 sur un livre inexistant, id repris dans le message")
        void livreInconnu() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(999_999, fixtures.getA1().getUserId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value("404"))
                    .andExpect(jsonPath("$.message").value(containsString("999999")));
        }

        @Test
        @DisplayName("404 sur un adherent inexistant")
        void adherentInconnu() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(), 999_999)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value(containsString("999999")));
        }
    }

    // ----------------------------------------------------- regles de gestion

    @Nested
    @DisplayName("POST - regles de gestion (409)")
    class ReglesDeGestion {

        @Test
        @DisplayName("RG-01 : reserver un livre disponible est refuse")
        void rg01() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL1().getBookId(),
                                    fixtures.getA1().getUserId())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value("409"))
                    .andExpect(jsonPath("$.message").value(containsString("RG-01")));
        }

        @Test
        @DisplayName("RG-02 : deuxieme reservation du meme adherent sur le meme livre refusee")
        void rg02() throws Exception {
            reserver(fixtures.getL2(), fixtures.getA1().getUserId());

            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA1().getUserId())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("RG-02")));
        }

        @Test
        @DisplayName("RG-02 ne vaut que pour le meme adherent : A2 peut reserver le meme livre")
        void rg02EstIndividuelle() throws Exception {
            reserver(fixtures.getL2(), fixtures.getA1().getUserId());

            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA2().getUserId())))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("RG-03 : la quatrieme reservation active est refusee")
        void rg03() throws Exception {
            Integer a2 = fixtures.getA2().getUserId();
            reserver(fixtures.getL2(), a2);
            reserver(fixtures.getL3(), a2);
            reserver(fixtures.getL4(), a2);

            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL5().getBookId(), a2)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("RG-03")));
        }

        @Test
        @DisplayName("RG-03 : une annulation libere une place")
        void rg03ApresAnnulation() throws Exception {
            Integer a2 = fixtures.getA2().getUserId();
            int premiere = reserver(fixtures.getL2(), a2);
            reserver(fixtures.getL3(), a2);
            reserver(fixtures.getL4(), a2);

            mockMvc.perform(patchAuth(ROUTE + "/{id}/annuler", premiere))
                    .andExpect(status().isOk());

            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL5().getBookId(), a2)))
                    .andExpect(status().isCreated());
        }
    }

    // ------------------------------------------------------ RG-04 appliquee

    /**
     * {@code dateExpiration} etait calculee, stockee, et jamais relue : une
     * reservation perimee restait EN_ATTENTE indefiniment et continuait d'occuper
     * une place du quota RG-03. Les statuts EXPIREE et DISPONIBLE n'etaient
     * ecrits nulle part.
     */
    @Nested
    @DisplayName("RG-04 : les reservations echues expirent")
    class Expiration {

        @Test
        @DisplayName("Le balayage passe une reservation echue en EXPIREE")
        void balayagePasseEnExpiree() throws Exception {
            int id = reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            forcerEcheanceDepassee(id);

            assertThat(reservationService.expirerLesReservationsEchues()).isEqualTo(1);

            mockMvc.perform(getAuth(ROUTE + "/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.EXPIREE.name()));
        }

        @Test
        @DisplayName("Une reservation encore valide n'est pas touchee")
        void reservationValideIntacte() throws Exception {
            int id = reserver(fixtures.getL2(), fixtures.getA1().getUserId());

            assertThat(reservationService.expirerLesReservationsEchues()).isZero();

            mockMvc.perform(getAuth(ROUTE + "/{id}", id))
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.EN_ATTENTE.name()));
        }

        /**
         * Le cas qui motivait le correctif : sans expiration, l'adherent restait
         * bloque a trois reservations pour toujours.
         */
        @Test
        @DisplayName("RG-03 : une reservation echue libere sa place du quota")
        void quotaLibereParExpiration() throws Exception {
            Integer a2 = fixtures.getA2().getUserId();
            int premiere = reserver(fixtures.getL2(), a2);
            reserver(fixtures.getL3(), a2);
            reserver(fixtures.getL4(), a2);

            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL5().getBookId(), a2)))
                    .andExpect(status().isConflict());

            forcerEcheanceDepassee(premiere);

            // Sans balayage prealable : la creation solde elle-meme les
            // reservations echues de l'adherent avant de juger son quota.
            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL5().getBookId(), a2)))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("RG-02 : une reservation echue ne bloque plus le meme livre")
        void rg02IgnoreLesEchues() throws Exception {
            Integer a1 = fixtures.getA1().getUserId();
            int premiere = reserver(fixtures.getL2(), a1);
            forcerEcheanceDepassee(premiere);

            mockMvc.perform(postAuth(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(), a1)))
                    .andExpect(status().isCreated());

            mockMvc.perform(getAuth(ROUTE + "/{id}", premiere))
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.EXPIREE.name()));
        }

        @Test
        @DisplayName("RG-06 : une reservation expiree ne peut plus etre annulee")
        void expireeEstUnEtatTerminal() throws Exception {
            int id = reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            forcerEcheanceDepassee(id);
            reservationService.expirerLesReservationsEchues();

            mockMvc.perform(patchAuth(ROUTE + "/{id}/annuler", id))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(containsString("RG-06")));
        }

        @Test
        @DisplayName("Le filtre ?statut=EXPIREE retrouve les reservations soldees")
        void filtreSurExpiree() throws Exception {
            int echue = reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            reserver(fixtures.getL3(), fixtures.getA1().getUserId());
            forcerEcheanceDepassee(echue);
            reservationService.expirerLesReservationsEchues();

            mockMvc.perform(getAuth(ROUTE).param("statut", ReservationStatut.EXPIREE.name()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].reservationId").value(echue));
        }
    }

    // ---------------------------------------------------------- consultation

    @Nested
    @DisplayName("GET - consultation et filtres")
    class Consultation {

        @Test
        @DisplayName("200 et tableau JSON sur la liste complete")
        void listeComplete() throws Exception {
            reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            reserver(fixtures.getL3(), fixtures.getA2().getUserId());

            mockMvc.perform(getAuth(ROUTE))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$", hasSize(2)));
        }

        @Test
        @DisplayName("Filtre ?adherentId= ne renvoie que les reservations de cet adherent")
        void filtreParAdherent() throws Exception {
            reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            reserver(fixtures.getL3(), fixtures.getA2().getUserId());

            mockMvc.perform(getAuth(ROUTE).param("adherentId", String.valueOf(fixtures.getA1().getUserId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].adherentId").value(fixtures.getA1().getUserId()));
        }

        @Test
        @DisplayName("Filtre ?statut= separe les actives des annulees")
        void filtreParStatut() throws Exception {
            Integer a1 = fixtures.getA1().getUserId();
            int annulee = reserver(fixtures.getL2(), a1);
            reserver(fixtures.getL3(), a1);
            mockMvc.perform(patchAuth(ROUTE + "/{id}/annuler", annulee)).andExpect(status().isOk());

            mockMvc.perform(getAuth(ROUTE).param("statut", ReservationStatut.EN_ATTENTE.name()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)));

            mockMvc.perform(getAuth(ROUTE).param("statut", ReservationStatut.ANNULEE.name()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].reservationId").value(annulee));
        }

        @Test
        @DisplayName("Les deux filtres se combinent")
        void filtresCombines() throws Exception {
            reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            reserver(fixtures.getL3(), fixtures.getA2().getUserId());

            mockMvc.perform(getAuth(ROUTE)
                            .param("statut", ReservationStatut.EN_ATTENTE.name())
                            .param("adherentId", String.valueOf(fixtures.getA2().getUserId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].adherentId").value(fixtures.getA2().getUserId()));
        }

        @Test
        @DisplayName("Liste vide plutot que 404 quand l'adherent n'a rien reserve")
        void listeVide() throws Exception {
            mockMvc.perform(getAuth(ROUTE).param("adherentId", String.valueOf(fixtures.getA3().getUserId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("400 sur une valeur de statut hors enumeration")
        void statutHorsEnumeration() throws Exception {
            mockMvc.perform(getAuth(ROUTE).param("statut", "NIMPORTEQUOI"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("200 sur consultation par id")
        void parId() throws Exception {
            int id = reserver(fixtures.getL2(), fixtures.getA1().getUserId());

            mockMvc.perform(getAuth(ROUTE + "/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.reservationId").value(id))
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.EN_ATTENTE.name()));
        }

        @Test
        @DisplayName("404 sur un id inexistant")
        void idInexistant() throws Exception {
            mockMvc.perform(getAuth(ROUTE + "/{id}", 999_999))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value("404"));
        }

        @Test
        @DisplayName("400 sur un id non numerique")
        void idNonNumerique() throws Exception {
            mockMvc.perform(getAuth(ROUTE + "/abc"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ------------------------------------------------------------ annulation

    @Nested
    @DisplayName("PATCH /{id}/annuler")
    class Annulation {

        @Test
        @DisplayName("200 et statut ANNULEE depuis EN_ATTENTE")
        void annulationReussie() throws Exception {
            int id = reserver(fixtures.getL2(), fixtures.getA1().getUserId());

            mockMvc.perform(patchAuth(ROUTE + "/{id}/annuler", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.reservationId").value(id))
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.ANNULEE.name()));
        }

        @Test
        @DisplayName("RG-06 : 409 a la seconde annulation")
        void doubleAnnulation() throws Exception {
            int id = reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            mockMvc.perform(patchAuth(ROUTE + "/{id}/annuler", id)).andExpect(status().isOk());

            mockMvc.perform(patchAuth(ROUTE + "/{id}/annuler", id))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value("409"))
                    .andExpect(jsonPath("$.message").value(containsString("RG-06")));
        }

        @Test
        @DisplayName("404 sur une reservation inexistante")
        void inexistante() throws Exception {
            mockMvc.perform(patchAuth(ROUTE + "/{id}/annuler", 999_999))
                    .andExpect(status().isNotFound());
        }
    }

    // ----------------------------------------------------------- suppression

    @Nested
    @DisplayName("DELETE /{id}")
    class Suppression {

        @Test
        @DisplayName("204 sans corps, puis 404 a la relecture")
        void suppressionReussie() throws Exception {
            int id = reserver(fixtures.getL2(), fixtures.getA1().getUserId());

            mockMvc.perform(deleteAuth(ROUTE + "/{id}", id))
                    .andExpect(status().isNoContent())
                    .andExpect(resultat -> assertThat(resultat.getResponse().getContentAsString()).isEmpty());

            mockMvc.perform(getAuth(ROUTE + "/{id}", id))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("404 sur une reservation inexistante")
        void inexistante() throws Exception {
            mockMvc.perform(deleteAuth(ROUTE + "/{id}", 999_999))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Supprimer libere le quota RG-03 comme le ferait une annulation")
        void suppressionLibereLeQuota() throws Exception {
            Integer a2 = fixtures.getA2().getUserId();
            int premiere = reserver(fixtures.getL2(), a2);
            reserver(fixtures.getL3(), a2);
            reserver(fixtures.getL4(), a2);

            mockMvc.perform(deleteAuth(ROUTE + "/{id}", premiere)).andExpect(status().isNoContent());

            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL5().getBookId(), a2)))
                    .andExpect(status().isCreated());
        }
    }

    // -------------------------------------------------------------- securite

    @Nested
    @DisplayName("Securite du groupe /api/reservations")
    class Securite {

        /**
         * Le groupe entier etait en {@code permitAll} : n'importe qui, sans
         * jeton, pouvait reserver, annuler ou supprimer.
         */
        @Test
        @DisplayName("401 sans jeton, sur chacune des cinq routes")
        void jetonExige() throws Exception {
            mockMvc.perform(post(ROUTE).contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA1().getUserId())))
                    .andExpect(status().isUnauthorized());
            mockMvc.perform(get(ROUTE)).andExpect(status().isUnauthorized());
            mockMvc.perform(get(ROUTE + "/{id}", 1)).andExpect(status().isUnauthorized());
            mockMvc.perform(patch(ROUTE + "/{id}/annuler", 1)).andExpect(status().isUnauthorized());
            mockMvc.perform(delete(ROUTE + "/{id}", 1)).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("401 sur un jeton illisible")
        void jetonInvalideRefuse() throws Exception {
            mockMvc.perform(get(ROUTE).header(AUTH, "Bearer pas.un.jeton"))
                    .andExpect(status().isUnauthorized());
        }

        /**
         * Le coeur du defaut : {@code adherentId} etait lu dans le corps sans
         * jamais etre confronte au jeton. A1 reservait au nom de A2.
         */
        @Test
        @DisplayName("403 quand un adherent reserve au nom d'un autre")
        void reservationPourAutruiRefusee() throws Exception {
            mockMvc.perform(post(ROUTE).header(AUTH, jetonA1())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA2().getUserId())))
                    .andExpect(status().isForbidden());

            assertThat(reservationRepository.findByAdherentUserId(
                    fixtures.getA2().getUserId())).isEmpty();
        }

        @Test
        @DisplayName("Un adherent reserve pour lui-meme sans difficulte")
        void reservationPourSoiAutorisee() throws Exception {
            mockMvc.perform(post(ROUTE).header(AUTH, jetonA1())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA1().getUserId())))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("Un administrateur reserve au nom de n'importe quel adherent")
        void administrateurAgitPourAutrui() throws Exception {
            mockMvc.perform(postAuth(ROUTE)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(demandeDeReservation(fixtures.getL2().getBookId(),
                                    fixtures.getA2().getUserId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.adherentId").value(fixtures.getA2().getUserId()));
        }

        @Test
        @DisplayName("403 sur la consultation, l'annulation et la suppression du bien d'autrui")
        void reservationDAutruiInaccessible() throws Exception {
            int resaDeA2 = reserver(fixtures.getL2(), fixtures.getA2().getUserId());

            mockMvc.perform(get(ROUTE + "/{id}", resaDeA2).header(AUTH, jetonA1()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch(ROUTE + "/{id}/annuler", resaDeA2).header(AUTH, jetonA1()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete(ROUTE + "/{id}", resaDeA2).header(AUTH, jetonA1()))
                    .andExpect(status().isForbidden());

            // Et la reservation d'autrui est toujours la, intacte.
            mockMvc.perform(getAuth(ROUTE + "/{id}", resaDeA2))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.statut").value(ReservationStatut.EN_ATTENTE.name()));
        }

        @Test
        @DisplayName("404 prime sur 403 : un identifiant inexistant ne se distingue pas")
        void inexistantResteEn404() throws Exception {
            mockMvc.perform(patch(ROUTE + "/{id}/annuler", 999_999).header(AUTH, jetonA1()))
                    .andExpect(status().isNotFound());
        }

        /**
         * Sans filtre, un adherent ne voit que les siennes ; reclamer celles d'un
         * autre est refuse plutot que silencieusement remplace.
         */
        @Test
        @DisplayName("La liste d'un adherent est restreinte a ses propres reservations")
        void listeRestreinte() throws Exception {
            reserver(fixtures.getL2(), fixtures.getA1().getUserId());
            reserver(fixtures.getL3(), fixtures.getA2().getUserId());

            mockMvc.perform(get(ROUTE).header(AUTH, jetonA1()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].adherentId").value(fixtures.getA1().getUserId()));

            mockMvc.perform(get(ROUTE).header(AUTH, jetonA1())
                            .param("adherentId", String.valueOf(fixtures.getA2().getUserId())))
                    .andExpect(status().isForbidden());

            // L'administrateur, lui, voit tout.
            mockMvc.perform(getAuth(ROUTE))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));
        }
    }
}
