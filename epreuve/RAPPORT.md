# Rapport — Module Réservation (Séance 2)

## Contexte

Dans la bibliothèque, un livre déjà emprunté ne peut pas être emprunté par quelqu'un d'autre. On veut permettre à un adhérent de le **réserver** : il sera prévenu dès qu'un exemplaire revient. Ce module a été ajouté au projet existant "Gestion de Bibliothèque" en respectant le découpage existant (entité, repository, service, contrôleur, DTO).

---

## Architecture respectée

| Couche | Fichier créé | Rôle |
|---|---|---|
| **Enum** | `entity/StatutReservation.java` | Définit les 5 statuts possibles |
| **Entité** | `entity/Reservation.java` | Modèle JPA de la réservation |
| **DTO entrée** | `entity/ReservationRequest.java` | Reçu du client (livreId + adherentId) |
| **DTO sortie** | `entity/ReservationResponse.java` | Retourné au client (jamais l'entité brute) |
| **Repository** | `dao/ReservationRepository.java` | Accès aux données (JpaRepository) |
| **Service** | `service/ReservationService.java` | Toute la logique métier + règles de gestion |
| **Contrôleur** | `controller/ReservationController.java` | 5 endpoints REST |
| **Exception** | `exceptions/ConflictException.java` | Erreur HTTP 409 pour conflits métier |

**Modification de fichier existant :**
- `pom.xml` : ajout de la dépendance `springdoc-openapi-ui` (Swagger)
- `WebSecurityConfiguration.java` : ouverture des endpoints `/api/reservations/**` et `/swagger-ui/**`

---

## Fichier entité : Reservation

| Champ | Type | Contrainte |
|---|---|---|
| `id` | Integer | Identifiant généré automatiquement (IDENTITY) |
| `livre` | Books | Relation ManyToOne vers Livre, obligatoire |
| `adherent` | Users | Relation ManyToOne vers l'utilisateur, obligatoire |
| `dateReservation` | Date | Générée par le serveur, jamais fournie par le client |
| `dateExpiration` | Date | Calculée = dateReservation + 7 jours (RG-04) |
| `statut` | StatutReservation | Énumération (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE) |

---

## Les 5 Endpoints

### 1. POST `/api/reservations` — Créer une réservation
- **Entrée** : JSON `{ "livreId": 1, "adherentId": 2 }`
- **Sortie** : 201 + DTO ReservationResponse
- **Erreurs** : 400 (champs manquants), 404 (livre/adhérent introuvable), 409 (RG-01, RG-02, RG-03)

### 2. GET `/api/reservations` — Lister les réservations
- **Paramètres optionnels** : `?adherentId=2` et/ou `?statut=EN_ATTENTE`
- **Sortie** : 200 + liste de ReservationResponse

### 3. GET `/api/reservations/{id}` — Consulter une réservation
- **Sortie** : 200 + ReservationResponse
- **Erreur** : 404 si introuvable

### 4. PATCH `/api/reservations/{id}/annuler` — Annuler une réservation
- **Sortie** : 200 + ReservationResponse avec statut ANNULEE
- **Erreurs** : 404 (introuvable), 409 (RG-05, RG-06)

### 5. DELETE `/api/reservations/{id}` — Supprimer une réservation
- **Sortie** : 204 (supprimée)
- **Erreur** : 404 si introuvable

---

## Flow complet : d'une requête client à la base de données

### Étape 1 — Le client envoie la requête
L'adhérent envoie un JSON avec uniquement `livreId` et `adherentId` :
```json
POST /api/reservations
{ "livreId": 2, "adherentId": 1 }
```

### Étape 2 — Le contrôleur reçoit la requête
`ReservationController.creerReservation()` reçoit le body JSON, le désérialise en objet `ReservationRequest` (DTO d'entrée), et appelle le service. **Aucune logique métier dans le contrôleur** — il délègue tout au service.

### Étape 3 — Le service valide et applique les règles de gestion
`ReservationService.creerReservation()` exécute les vérifications dans cet ordre :
1. Validation des champs obligatoires (400)
2. Vérification que le livre existe en base (404)
3. Vérification que l'adhérent existe en base (404)
4. **RG-01** : Vérification de la disponibilité du livre
5. **RG-02** : Vérification de la double réservation
6. **RG-03** : Vérification du nombre max de réservations
7. **RG-04** : Calcul de la date d'expiration
8. Création et sauvegarde de l'entité

### Étape 4 — Le service retourne un DTO de sortie
L'entité `Reservation` n'est **jamais** retournée au contrôleur. Le service la convertit en `ReservationResponse` (DTO de sortie) via la méthode `toResponse()`. Le contrôleur renvoie ce DTO au client avec le code HTTP approprié (201).

### Schéma résumé du flow
```
Client (JSON) → Contrôleur → Service → Repository → Base PostgreSQL
              (DTO entrée)  (logique)  (requêtes)  (données)
                  ↑                                              ↓
              (DTO sortie) ← Service ← Repository ← Base PostgreSQL
```

---

## Règles de gestion implémentées (détail technique)

### RG-01 : On ne peut réserver qu'un livre indisponible

**Objectif** : Un livre qui a encore des exemplaires en rayon (noOfCopies > 0) n'a pas besoin d'être réservé — on peut l'emprunter directement. La réservation n'a de sens que quand le livre est **indisponible** (noOfCopies = 0).

**Où dans le code** : `ReservationService.creerReservation()`

**Comment ça marche techniquement** :
1. Le service récupère l'objet `Books` depuis la base via `booksRepository.findById(livreId)`
2. Il vérifie la propriété `noOfCopies` de cet objet
3. Si `noOfCopies > 0` → le livre est encore disponible → **refus** avec `ConflictException` (409)
4. Si `noOfCopies == 0` → le livre est indisponible → la réservation peut continuer

```java
// Code exact dans ReservationService.java
Books livre = booksRepository.findById(request.getLivreId())
    .orElseThrow(() -> new NotFoundException(...));

if (livre.getNoOfCopies() > 0) {
    throw new ConflictException(
        "RG-01 : On ne peut réserver qu'un livre indisponible. " +
        "Le livre \"" + livre.getBookName() + \"\" est encore disponible (" +
        livre.getNoOfCopies() + " exemplaire(s)).");
}
```

**Exemple concret** : Le livre "L'Étranger" (ID 2) a `noOfCopies = 0` → réservation autorisée. Le livre "Le Petit Prince" (ID 1) a `noOfCopies = 3` → réservation refusée.

---

### RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre

**Objectif** : Empêcher qu'un même adhérent réserve plusieurs fois le même livre (inutile et bloquant pour les autres).

**Définition** : Une réservation est dite **active** si son statut est `EN_ATTENTE` ou `DISPONIBLE`.

**Où dans le code** : `ReservationService.creerReservation()`

**Comment ça marche techniquement** :
1. Le service appelle le repository avec une requête JPQL qui cherche les réservations correspondant à ce livre ET cet adhérent ET dont le statut est dans la liste [EN_ATTENTE, DISPONIBLE]
2. La requête SQL générée est : `SELECT * FROM Reservation WHERE livre_id = ? AND adherent_id = ? AND statut IN ('EN_ATTENTE', 'DISPONIBLE')`
3. Si la requête retourne **au moins un résultat** → l'adhérent a déjà une réservation active pour ce livre → **refus** (409)
4. Si la requête retourne **aucun résultat** → pas de doublon → la réservation peut continuer

```java
// Requête dans ReservationRepository
List<Reservation> findByLivreBookIdAndAdherentUserIdAndStatutIn(
    Integer livreId, Integer adherentId, List<StatutReservation> statuts);

// Utilisation dans ReservationService
List<Reservation> reservationsExistantes = reservationRepository
    .findByLivreBookIdAndAdherentUserIdAndStatutIn(
        request.getLivreId(), request.getAdherentId(), STATUTS_ACTIFS);
if (!reservationsExistantes.isEmpty()) {
    throw new ConflictException(
        "RG-02 : Un adhérent ne peut avoir qu'une seule réservation active " +
        "sur un même livre.");
}
```

**Exemple concret** : Samuel Essino (ID 1) réserve "L'Étranger" (ID 2) → la réservation est enregistrée avec statut `EN_ATTENTE`. S'il essaie de réserver à nouveau "L'Étranger" → la requête trouve la réservation existante → refus RG-02.

**Pourquoi c'est important** : Sans cette règle, un adhérent pourrait bloquer un livre en le réservant 10 fois, empêchant d'autres adhérents d'y accéder.

---

### RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées

**Objectif** : Limiter le nombre de réservations actives par adhérent pour éviter qu'un seul utilisateur ne bloque toute la bibliothèque.

**Où dans le code** : `ReservationService.creerReservation()`

**Comment ça marche techniquement** :
1. Le service appelle une requête de comptage dans le repository
2. La requête SQL générée est : `SELECT COUNT(*) FROM Reservation WHERE adherent_id = ? AND statut IN ('EN_ATTENTE', 'DISPONIBLE')`
3. Si le compte est **>= 3** → l'adhérent a déjà atteint la limite → **refus** (409)
4. Si le compte est **< 3** → la réservation peut continuer

```java
// Requête dans ReservationRepository
countByAdherentUserIdAndStatutIn(Integer adherentId, List<StatutReservation> statuts);

// Utilisation dans ReservationService
long nbReservationsActives = reservationRepository
    .countByAdherentUserIdAndStatutIn(request.getAdherentId(), STATUTS_ACTIFS);
if (nbReservationsActives >= 3) {
    throw new ConflictException(
        "RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.");
}
```

**Exemple concret** : Samuel Essino a déjà 3 réservations actives (livres 2, 4, 6). Il essaie de réserver le livre 8 → la requête retourne 3 → refus RG-03. Si une de ses réservations est annulée (statut → ANNULEE), elle n'est plus comptée comme active, et il peut à nouveau réserver.

**Cas limite** : La vérification RG-03 est effectuée **après** RG-01 et RG-02. Ainsi, même si les deux premières règles passent, RG-03 peut encore bloquer la réservation.

---

### RG-04 : dateExpiration = dateReservation + 7 jours

**Objectif** : Donner un délai de 7 jours à l'adhérent pour récupérer son livre une fois la réservation devenue DISPONIBLE (un exemplaire est revenu).

**Où dans le code** : `ReservationService.creerReservation()`

**Comment ça marche techniquement** :
1. Le service capture la date/heure actuelle : `new Date()` → `dateReservation`
2. Il crée un objet `Calendar` à partir de cette date
3. Il ajoute 7 jours avec `calendar.add(Calendar.DAY_OF_MONTH, 7)`
4. Il récupère le résultat : `calendar.getTime()` → `dateExpiration`
5. Les deux dates sont sauvegardées dans l'entité Reservation
6. **Côté client** : le client n'envoie **jamais** ces dates — elles sont 100% calculées par le serveur

```java
Date dateReservation = new Date();
Calendar calendar = Calendar.getInstance();
calendar.setTime(dateReservation);
calendar.add(Calendar.DAY_OF_MONTH, 7);  // +7 jours
Date dateExpiration = calendar.getTime();

reservation.setDateReservation(dateReservation);
reservation.setDateExpiration(dateExpiration);
```

**Pourquoi côté serveur** : Si le client pouvait fournir ces dates, il pourrait manipuler le délai (mettre une date d'expiration dans 1 an, par exemple). Le calcul côté serveur garantit l'intégrité de la règle.

---

### RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE

**Objectif** : Seules les réservations **actives** (en attente ou disponibles) peuvent être annulées. Une réservation déjà honorée (livre récupéré) ou expirée ne peut pas être annulée rétroactivement.

**Où dans le code** : `ReservationService.annulerReservation()`

**Comment ça marche techniquement** :
1. Le service récupère la réservation par son ID depuis la base
2. Il vérifie le statut actuel de la réservation
3. Si le statut est `EN_ATTENTE` ou `DISPONIBLE` → annulation autorisée → le statut passe à `ANNULEE`
4. Si le statut est **autre chose** (ANNULEE, EXPIREE, HONOREE) → refus avec `ConflictException` (409)

```java
// Vérification RG-06 (faite en PREMIER avant RG-05)
if (reservation.getStatut() == StatutReservation.ANNULEE ||
    reservation.getStatut() == StatutReservation.EXPIREE ||
    reservation.getStatut() == StatutReservation.HONOREE) {
    throw new ConflictException(
        "RG-06 : Une réservation " + reservation.getStatut() +
        " ne peut plus changer d'état.");
}

// Vérification RG-05
if (reservation.getStatut() != StatutReservation.EN_ATTENTE &&
    reservation.getStatut() != StatutReservation.DISPONIBLE) {
    throw new ConflictException(
        "RG-05 : Une réservation ne peut être annulée que si son statut " +
        "est EN_ATTENTE ou DISPONIBLE.");
}

// Si tout est OK, on annule
reservation.setStatut(StatutReservation.ANNULEE);
reservationRepository.save(reservation);
```

**Ordre des vérifications** : RG-06 est vérifié **avant** RG-05 pour donner un message d'erreur plus précis. Si une réservation est déjà ANNULEE, le message dit "RG-06 : ... ne peut plus changer d'état" au lieu du message plus générique de RG-05.

**Exemple concret** : 
- Réservation avec statut `EN_ATTENTE` → annulation autorisée → statut devient `ANNULEE`
- Réservation avec statut `DISPONIBLE` → annulation autorisée → statut devient `ANNULEE`
- Réservation avec statut `HONOREE` → annulation refusée (RG-06)

---

### RG-06 : Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état

**Objectif** : Ces trois statuts sont **finaux** — une fois atteints, la réservation est dans un état définitif qui ne peut plus évoluer.

- **ANNULEE** : l'adhérent a annulé sa réservation
- **EXPIREE** : le délai de 7 jours (RG-04) est dépassé sans que l'adhérent ait récupéré le livre
- **HONOREE** : l'adhérent a récupéré le livre réservé

**Où dans le code** : `ReservationService.annulerReservation()`

**Comment ça marche techniquement** :
1. C'est la **première** vérification effectuée dans la méthode `annulerReservation()`
2. Si le statut est `ANNULEE`, `EXPIREE` ou `HONOREE` → **refus immédiat** (409) sans vérifier aucune autre règle
3. C'est un "mur" de protection : on ne peut pas passer d'un état final à un autre

```java
// Premier check dans annulerReservation()
if (reservation.getStatut() == StatutReservation.ANNULEE ||
    reservation.getStatut() == StatutReservation.EXPIREE ||
    reservation.getStatut() == StatutReservation.HONOREE) {
    throw new ConflictException(
        "RG-06 : Une réservation " + reservation.getStatut() +
        " ne peut plus changer d'état.");
}
```

**Pourquoi c'est séparé de RG-05** : RG-05 dit "on peut annuler si EN_ATTENTE ou DISPONIBLE". RG-06 dit "on ne peut PAS changer un état final". Ce sont deux règles distinctes qui couvrent des cas différents. RG-06 est plus fort : même si on essayait d'ajouter d'autres opérations de changement d'état (pas seulement l'annulation), RG-06 bloquerait.

**Machine à états des statuts** :
```
EN_ATTENTE → DISPONIBLE (quand un exemplaire revient)
EN_ATTENTE → ANNULEE (annulation par l'adhérent)
EN_ATTENTE → EXPIREE (délai dépassé)
DISPONIBLE → HONOREE (adhérent récupère le livre)
DISPONIBLE → ANNULEE (annulation par l'adhérent)
DISPONIBLE → EXPIREE (délai dépassé)
ANNULEE   → [ÉTAT FINAL, pas de transition]
EXPIREE   → [ÉTAT FINAL, pas de transition]
HONOREE   → [ÉTAT FINAL, pas de transition]
```

---

## Validation des données en entrée

**Où dans le code** : `ReservationService.creerReservation()`

**Comment ça marche techniquement** :

Avant même de触er la base de données, le service vérifie que les champs obligatoires sont présents dans le `ReservationRequest` :

```java
if (request.getLivreId() == null && request.getAdherentId() == null) {
    throw new IllegalArgumentException(
        "Les champs 'livreId' et 'adherentId' sont obligatoires.");
}
if (request.getLivreId() == null) {
    throw new IllegalArgumentException(
        "Le champ 'livreId' est obligatoire.");
}
if (request.getAdherentId() == null) {
    throw new IllegalArgumentException(
        "Le champ 'adherentId' est obligatoire.");
}
```

Spring Boot convertit automatiquement `IllegalArgumentException` en réponse **400 Bad Request** avec le message d'erreur dans le body JSON.

---

## Résumé des 6 règles de gestion

| RG | Règle | Méthode | Vérification technique | Code HTTP |
|---|---|---|---|---|
| **RG-01** | Réserver un livre indisponible uniquement | `creerReservation()` | `livre.getNoOfCopies() > 0` | 409 |
| **RG-02** | Une seule réservation active par livre/adhérent | `creerReservation()` | Requête JPQL sur statut actif | 409 |
| **RG-03** | Max 3 réservations actives simultanées | `creerReservation()` | `COUNT(*)` sur statuts actifs | 409 |
| **RG-04** | dateExpiration = dateReservation + 7j | `creerReservation()` | `Calendar.add(DAY_OF_MONTH, 7)` | — |
| **RG-05** | Annulation si EN_ATTENTE ou DISPONIBLE | `annulerReservation()` | `getStatut() != EN_ATTENTE && != DISPONIBLE` | 409 |
| **RG-06** | État final non modifiable | `annulerReservation()` | `getStatut() == ANNULEE \|\| EXPIREE \|\| HONOREE` | 409 |

**Ordre d'exécution dans `creerReservation()`** :
1. Validation 400 (champs manquants)
2. Vérification 404 (livre existe ?)
3. Vérification 404 (adhérent existe ?)
4. RG-01 (livre indisponible ?)
5. RG-02 (pas de doublon ?)
6. RG-03 (max 3 ?)
7. RG-04 (calcul dateExpiration)
8. Sauvegarde en base

**Ordre d'exécution dans `annulerReservation()`** :
1. Vérification 404 (réservation existe ?)
2. RG-06 (état final ?) — vérifié en premier pour message précis
3. RG-05 (statut annulable ?)
4. Changement de statut vers ANNULEE
5. Sauvegarde en base

---

## DTOs

### ReservationRequest (entrée)
Le client n'envoie que `livreId` et `adherentId`. Tout le reste est déterminé par le serveur.

### ReservationResponse (sortie)
Retourne : `id`, `livreId`, `livreNom`, `adherentId`, `adherentNom`, `dateReservation`, `dateExpiration`, `statut`

L'entité `Reservation` ne sort **jamais** directement du service.

---

## Validation

Une requête sans `livreId` ou sans `adherentId` est refusée en **400** avec un message précisant lequel manque :
- Les deux manquent → *"Les champs 'livreId' et 'adherentId' sont obligatoires."*
- Seul `livreId` manque → *"Le champ 'livreId' est obligatoire."*
- Seul `adherentId` manque → *"Le champ 'adherentId' est obligatoire."*

---

## Gestion des erreurs

| Code HTTP | Type d'erreur | Exemple |
|---|---|---|
| **400** | Validation (champs manquants) | `livreId` ou `adherentId` absent |
| **404** | Identifiant inconnu | Livre, adhérent ou réservation introuvable |
| **409** | Règle de gestion violée | RG-01, RG-02, RG-03, RG-05, RG-06 |

L'exception `ConflictException` est annotée `@ResponseStatus(HttpStatus.CONFLICT)` pour renvoyer automatiquement le code 409.

---

## Swagger / Documentation API

La dépendance `springdoc-openapi-ui` (v1.6.15) a été ajoutée au `pom.xml`. Les endpoints sont accessibles via :
- **Swagger UI** : `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON** : `http://localhost:8080/v3/api-docs`

Les 5 endpoints apparaissent dans Swagger avec leurs méthodes HTTP, chemins et codes de retour documentés.

---

## Données de test initialisées

Le fichier `data.sql` initialise automatiquement la base au démarrage avec :

### 10 Livres

| ID | Titre | Auteur | Genre | Exemplaires | Disponible ? |
|---|---|---|---|---|---|
| 1 | Le Petit Prince | Antoine de Saint-Exupéry | Conte | 3 | ✅ Oui |
| 2 | L'Étranger | Albert Camus | Roman | 0 | ❌ Non (réservable) |
| 3 | Les Misérables | Victor Hugo | Roman | 2 | ✅ Oui |
| 4 | Germinal | Émile Zola | Roman | 0 | ❌ Non (réservable) |
| 5 | Madame Bovary | Gustave Flaubert | Roman | 1 | ✅ Oui |
| 6 | Le Rouge et le Noir | Stendhal | Roman | 0 | ❌ Non (réservable) |
| 7 | Notre-Dame de Paris | Victor Hugo | Roman | 4 | ✅ Oui |
| 8 | Candide | Voltaire | Philosophie | 0 | ❌ Non (réservable) |
| 9 | Du côté de chez Swann | Marcel Proust | Roman | 2 | ✅ Oui |
| 10 | La Peste | Albert Camus | Roman | 0 | ❌ Non (réservable) |

> **5 livres réservables** (noOfCopies = 0) : IDs 2, 4, 6, 8, 10
> **5 livres non réservables** (noOfCopies > 0) : IDs 1, 3, 5, 7, 9

### 3 Utilisateurs de test

| ID | Nom | Identifiant | Mot de passe |
|---|---|---|---|
| 1 | Samuel Essino | samuel.essino | password123 |
| 2 | Jean Dupont | jean.dupont | password123 |
| 3 | Marie Martin | marie.martin | password123 |

---

## Instructions de test

### Prérequis
1. Le serveur doit tourner : `cd bibliotheque-backend && mvn spring-boot:run`
2. La base PostgreSQL doit être accessible sur `localhost:5434/bibliotheque`
3. Les données sont insérées automatiquement au démarrage via `data.sql`

### Lancer le serveur
```bash
cd bibliotheque-backend && mvn spring-boot:run
```

### Tester avec Swagger UI
1. Ouvre `http://localhost:8080/swagger-ui.html`
2. Cherche le groupe **Reservation**
3. Clique sur chaque endpoint pour le tester directement depuis l'interface

### Tester avec curl (terminal)

#### Test 1 — Créer une réservation (✅ Succès attendu)
Réserver le livre "L'Étranger" (ID 2, indisponible) pour Samuel Essino (ID 1) :
```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 2, "adherentId": 1}'
```
**Attendu** : 201 Created avec le statut `EN_ATTENTE`

#### Test 2 — Créer une réservation pour un livre disponible (❌ RG-01)
Essayer de réserver "Le Petit Prince" (ID 1, disponible) :
```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 1, "adherentId": 1}'
```
**Attendu** : 409 Conflict — "RG-01 : On ne peut réserver qu'un livre indisponible"

#### Test 3 — Réservation en double (❌ RG-02)
Réserver à nouveau "L'Étranger" pour Samuel Essino :
```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 2, "adherentId": 1}'
```
**Attendu** : 409 Conflict — "RG-02 : Un adhérent ne peut avoir qu'une seule réservation active"

#### Test 4 — Dépasser 3 réservations (❌ RG-03)
Samuel Essino réserve les livres 4, 6 et 8 (encore indisponibles) :
```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 4, "adherentId": 1}'

curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 6, "adherentId": 1}'

curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 8, "adherentId": 1}'
```
Les 3 premières réservations créées (dont celle du Test 1) passent. La 4e est refusée :
```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 10, "adherentId": 1}'
```
**Attendu** : 409 Conflict — "RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives"

#### Test 5 — Lister les réservations
```bash
curl http://localhost:8080/api/reservations
```
Filtrer par adhérent :
```bash
curl "http://localhost:8080/api/reservations?adherentId=1"
```
Filtrer par statut :
```bash
curl "http://localhost:8080/api/reservations?statut=EN_ATTENTE"
```
**Attendu** : 200 OK avec la liste des réservations

#### Test 6 — Consulter une réservation par ID
Remplace `{id}` par l'ID d'une réservation existante :
```bash
curl http://localhost:8080/api/reservations/{id}
```
**Attendu** : 200 OK avec les détails de la réservation

#### Test 7 — Annuler une réservation (✅ Succès attendu)
Annule la réservation ID 1 (statut EN_ATTENTE) :
```bash
curl -X PATCH http://localhost:8080/api/reservations/1/annuler
```
**Attendu** : 200 OK avec statut `ANNULEE`

#### Test 8 — Annuler une réservation déjà annulée (❌ RG-06)
Réessayer d'annuler la même réservation :
```bash
curl -X PATCH http://localhost:8080/api/reservations/1/annuler
```
**Attendu** : 409 Conflict — "RG-06 : Une réservation ANNULEE ne peut plus changer d'état"

#### Test 9 — Champs manquants (❌ Validation 400)
```bash
curl -X POST http://localhost:8080/api/reservations \
  -H "Content-Type: application/json" \
  -d '{"livreId": 2}'
```
**Attendu** : 400 Bad Request — "Le champ 'adherentId' est obligatoire."

#### Test 10 — ID inexistant (❌ 404)
```bash
curl http://localhost:8080/api/reservations/9999
```
**Attendu** : 404 Not Found — "Réservation avec l'id 9999 introuvable."

#### Test 11 — Supprimer une réservation
```bash
curl -X DELETE http://localhost:8080/api/reservations/1
```
**Attendu** : 204 No Content

---

## Résumé des fichiers créés/modifiés

| Fichier | Action |
|---|---|
| `entity/StatutReservation.java` | **Créé** |
| `entity/Reservation.java` | **Créé** |
| `entity/ReservationRequest.java` | **Créé** |
| `entity/ReservationResponse.java` | **Créé** |
| `dao/ReservationRepository.java` | **Créé** |
| `service/ReservationService.java` | **Créé** |
| `controller/ReservationController.java` | **Créé** |
| `exceptions/ConflictException.java` | **Créé** |
| `resources/data.sql` | **Créé** (10 livres + 3 utilisateurs de test) |
| `pom.xml` | **Modifié** (ajout springdoc-openapi-ui) |
| `WebSecurityConfiguration.java` | **Modifié** (ouverture des endpoints réservation + swagger) |
| `application.properties` | **Modifié** (exécution de data.sql après Hibernate) |
