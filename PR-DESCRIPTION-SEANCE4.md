# Pull Request : Sécuriser et tester le module Réservation (Séance 4)

## Résumé
L'API de réservation était ouverte à tous. Cette PR la ferme avec Spring Security
(rôles `ADHERENT` / `BIBLIOTHECAIRE`), impose l'authentification sur tous les
endpoints (`RS-01`), applique les autorisations par rôle (`RS-02`), garantit qu'un
adhérent ne voit et ne modifie que ses propres réservations (`RS-03`, `RS-05`), et
fait venir l'identité du jeton et jamais du corps de la requête (`RS-04`).
Deux tests automatisés prouvent ces règles (test unitaire sur `RG-03`, test d'intégration
sur `GET /api/reservations`).

## Sécurité

### Rôles
Réutilisés les rôles existants du projet (entité `Role`) : les rôles `ADHERENT` et
`BIBLIOTHECAIRE` sont créés dans `db-init/init.sh` (idempotent). Les autorités Spring
`ROLE_ADHERENT` / `ROLE_BIBLIOTHECAIRE` sont produites par `JwtService.getAuthority()`.

### Matrice d'autorisations
| Endpoint | Anonyme | ADHERENT | BIBLIOTHECAIRE |
|----------|---------|----------|----------------|
| POST `/api/reservations` | 401 | OUI (lui-même, **RS-04**) | OUI (n'importe qui) |
| GET `/api/reservations` | 401 | OUI (ses réservations, **RS-05**) | OUI (toutes) |
| GET `/api/reservations/{id}` | 401 | OUI si à lui (**RS-03**) | OUI (toutes) |
| PATCH `/api/reservations/{id}/annuler` | 401 | OUI si à lui (**RS-03**) | OUI (toutes) |
| DELETE `/api/reservations/{id}` | 401 | 403 (**RS-02**) | OUI |

Tout est implémenté dans `ReservationController` :
- `@PreAuthorize("hasAnyRole('ADHERENT','BIBLIOTHECAIRE')")` sur les lectures/création,
- `@PreAuthorize("hasRole('BIBLIOTHECAIRE')")` sur le DELETE,
- helper `verifierAcces(id)` qui renvoie 403 si la réservation n'appartient pas à l'adhérent,
- helper `utilisateurCourant()` qui lit l'identité depuis le `SecurityContext` posé par `JwtRequestFilter`.

## Où chaque règle est implémentée

### RS-01 — Sans token → 401
`WebSecurityConfiguration.configure()` : `/api/reservations/**` a été **retiré** de
`permitAll()`. Il retombe donc sous `.anyRequest().authenticated()` et le
`JwtAuthenticationEntryPoint` renvoie 401 à tout utilisateur non authentifié.

### RS-02 — Action réservée au bibliothécaire par un ADHERENT → 403
`ReservationController.supprimer()` : annotation `@PreAuthorize("hasRole('BIBLIOTHECAIRE')")`.
Un ADHERENT authentifié est rejeté par Spring Security avec un 403 (via
`ExceptionTranslationFilter`).

### RS-03 — Accès à la réservation d'un autre → 403
`ReservationController.verifierAcces(id)` (utilisé par `consulter` et `annuler`) :
si l'appelant n'est pas bibliothécaire et que le `adherentId` de la réservation diffère
de l'utilisateur courant, une `ForbiddenException` est levée → mappée en 403 par
`GlobalExceptionHandler.handleForbidden()`.

### RS-04 — Identité depuis le token, pas le corps
`ReservationController.creer()` : pour un ADHERENT, `request.setAdherentId(utilisateurCourant().getUserId())`
écrase systématiquement l'`adherentId` reçu dans le corps. Le bibliothécaire, lui, peut
créer pour n'importe qui.

### RS-05 — Un ADHERENT ne voit que ses réservations
`ReservationController.lister()` : pour un ADHERENT, le filtre `adherentId` est forcé à
l'utilisateur courant (`estBibliothecaire() ? adherentId : utilisateurCourant().getUserId()`).

## Distinction 401 / 403
- **401 Unauthorized** : token absent/invalide/expiré → `JwtRequestFilter` ne pose pas
  d'authentification → `JwtAuthenticationEntryPoint` → 401.
- **403 Forbidden** : utilisateur authentifié mais sans le droit → `@PreAuthorize`
  (Spring Security) ou `ForbiddenException` (contrôles de propriété).
> On ne renvoie jamais 403 à un non-authentifié, ni 401 à un authentifié sans droits.

## Tests

### Test unitaire — `ReservationServiceTest` (RG-03, repository simulé)
`src/test/java/.../ReservationServiceTest.java` — Mockito, aucune base requise :
- `rg03_adherent_avec_deux_reservations_actives_peut_creer_une_troisieme`
- `rg03_adherent_avec_trois_reservations_actives_recoit_un_refus`

### Test d'intégration — `ReservationSecurityIntegrationTest` (endpoint sécurisé)
`src/test/java/.../ReservationSecurityIntegrationTest.java` — `@SpringBootTest`
+ `MockMvc` + H2 en mémoire (profil `test`), aucune base Postgres locale nécessaire :
- `sansToken_getReservations_renvoie_401` (RS-01)
- `adherentAuthentifie_getReservations_renvoie_200_avec_ses_seules_reservations` (RS-05)
- `adherent_accedant_a_la_reservation_dun_autre_recoit_403` (RS-03)
- + `adherent_tentant_supprimer_une_reservation_recoit_403` (RS-02)
- + `bibliothecaire_authentifie_getReservations_voit_toutes_les_reservations`
- + `adherent_creant_une_reservation_au_nom_dun_autre_garde_son_identite` (RS-04)

### Commande
```bash
cd bibliotheque-backend
mvn test
```

### Résultat
```
Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Détail : `BibliothequeApplicationTests` (1), `ReservationSecurityIntegrationTest` (6),
`ReservationServiceTest` (4).

## Comptes de démonstration (passage formateur) — mot de passe `demo123`
Créés par `db-init/seed-demo-securite.sql` (idempotent) :
| Compte | Rôle | Réservation |
|--------|------|-------------|
| `adherent1` | ADHERENT | 1 (livre 2) |
| `adherent2` | ADHERENT | 1 (livre 3) |
| `bibliothecaire` | BIBLIOTHECAIRE | — |

## Bonus
- **Expiration du token** : `JwtUtil`/`JwtRequestFilter` gèrent `ExpiredJwtException`
  (« JWT Token has expired »).
- **RG-01** : test unitaire existant `rg01_devrait_refuser_la_reservation_dun_livre_disponible`.
- **Journalisation des refus** : `GlobalExceptionHandler.handleForbidden()` logge en WARN
  chaque 403 de propriété (RS-03).