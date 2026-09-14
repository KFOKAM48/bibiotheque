# Documentation — sécurité et tests du module Réservation

## Résultat obtenu

La commande suivante a été exécutée depuis le dossier `bibliotheque-backend` :

```bash
./mvnw test
```

Résultat attendu et obtenu :

```text
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Les tests ne nécessitent pas le démarrage de PostgreSQL : les accès aux données sont simulés ou remplacés par des mocks.

## Frameworks et outils utilisés

| Outil | Utilisation |
|---|---|
| Maven Wrapper (`mvnw`) | Lance la compilation et tous les tests avec `./mvnw test`. |
| JUnit 5 | Framework de tests Java : `@Test`, assertions et cycle de vie des tests. |
| Mockito | Crée les faux repositories (`@Mock`) afin de tester le service sans base de données. |
| Spring Boot Test | Prépare le contexte de test Spring. |
| Spring MVC Test / MockMvc | Simule des requêtes HTTP vers les endpoints REST sans démarrer un vrai serveur. |
| Spring Security Test | Permet de tester la sécurité JWT et les réponses HTTP `401`, `403` et `200`. |
| Jasmine + Karma | Framework et lanceur de tests unitaires Angular du bloc Réservation. |
| HttpClientTestingModule | Simule les appels HTTP Angular sans appeler le backend. |

Ces dépendances sont fournies dans `bibliotheque-backend/pom.xml` par `spring-boot-starter-test` et `spring-security-test`.

## Tests unitaires : règle RG-03

Fichier : `bibliotheque-backend/src/test/java/com/ibizabroker/bibliotheque/service/ReservationServiceTest.java`

### Objectif

La règle RG-03 limite chaque adhérent à trois réservations actives. Le test vérifie les deux situations demandées :

1. Avec deux réservations actives, l'adhérent peut créer la troisième.
2. Avec trois réservations actives, une nouvelle création est refusée.

### Méthode utilisée

Le test utilise Mockito :

```java
@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {
    @Mock private ReservationRepository reservationRepository;
    @Mock private BooksRepository booksRepository;
    @Mock private UsersRepository usersRepository;
}
```

`@Mock` remplace les repositories par des objets simulés. Aucune connexion à PostgreSQL n'est donc faite.

Pour simuler le nombre de réservations actives, le test prépare le comportement du repository :

```java
when(reservationRepository.countByAdherentUserIdAndStatutIn(...)).thenReturn(2L);
```

Dans le premier cas, la méthode `create` ne doit lever aucune exception et `save` doit être appelé.

```java
assertDoesNotThrow(() -> reservationService.create(request));
verify(reservationRepository).save(any());
```

Dans le second cas, le repository retourne `3L`. Le service doit alors lever `BusinessRuleException` et ne doit pas enregistrer de réservation.

```java
assertThrows(BusinessRuleException.class, () -> reservationService.create(request));
verify(reservationRepository, never()).save(any());
```

## Test d'intégration : endpoint sécurisé

Fichier : `bibliotheque-backend/src/test/java/com/ibizabroker/bibliotheque/controller/ReservationSecurityIntegrationTest.java`

### Objectif

Ce test vérifie que les règles de sécurité fonctionnent sur de vraies requêtes HTTP simulées vers l'API.

Il utilise :

```java
@WebMvcTest(ReservationController.class)
```

Cette annotation charge le contrôleur, Spring MVC et Spring Security, mais pas toute l'application ni une base de données réelle.

`MockMvc` envoie des requêtes HTTP de test :

```java
mockMvc.perform(get("/api/reservations"))
       .andExpect(status().isUnauthorized());
```

### Cas vérifiés

| Nom du test | Requête simulée | Résultat attendu | Règle prouvée |
|---|---|---:|---|
| `getReservations_withoutToken_returns401` | `GET /api/reservations` sans header `Authorization` | `401` | RS-01 |
| `getReservations_withAdherentToken_returns200` | `GET /api/reservations` avec JWT d'un adhérent | `200` | Authentification valide |
| `getOtherAdherentReservation_withAdherentToken_returns403` | `GET /api/reservations/42` avec JWT d'un autre adhérent | `403` | RS-03 |

Le JWT utilisé par les tests est généré avec `JwtUtil`, puis ajouté à la requête :

```java
mockMvc.perform(get("/api/reservations")
        .header("Authorization", "Bearer " + adherentToken))
       .andExpect(status().isOk());
```

## Règles de sécurité implémentées

| Règle | Implémentation |
|---|---|
| RS-01 | La configuration Spring Security exige une authentification pour `/api/reservations/**`. Sans JWT, Spring répond `401`. |
| RS-02 | Le service vérifie le rôle connecté. La suppression est réservée au bibliothécaire. |
| RS-03 | Avant la lecture ou l'annulation, le service compare l'identifiant de l'adhérent connecté avec le propriétaire de la réservation. |
| RS-04 | Lors de la création par un adhérent, son identifiant est récupéré depuis le JWT ; la valeur `adherentId` envoyée dans le JSON est ignorée. |
| RS-05 | Pour un adhérent, `GET /api/reservations` force le filtre sur son propre identifiant, même si un autre `adherentId` est fourni dans l'URL. |

Les rôles demandés `ADHERENT` et `BIBLIOTHECAIRE` sont pris en charge. Les rôles historiques du projet, `User` et `Admin`, restent aussi compatibles.

## Commande à présenter

Depuis un terminal :

```bash
cd /home/yanis/Bureau/bibiotheque/bibliotheque-backend
./mvnw test
```

Une capture montrant `Tests run: 5, Failures: 0, Errors: 0` et `BUILD SUCCESS` doit être placée dans la Pull Request.

## Tests frontend ajoutés

Les nouveaux tests Angular sont limités au bloc `Reservation` et se trouvent dans `bibliotheque-frontend/src/app` :

- `_service/reservation.service.spec.ts` vérifie les requêtes `GET`, `POST` et `PATCH` du module réservation.
- `reservations/reservations.component.spec.ts` vérifie le chargement, l'erreur de chargement et la création depuis l'écran de réservation.

Ils s'exécutent avec :

```bash
cd bibliotheque-frontend
npm test -- --watch=false --browsers=ChromeHeadless
```
