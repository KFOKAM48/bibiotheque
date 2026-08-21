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

## Règles de gestion implémentées

### RG-01 : Réserver uniquement un livre indisponible
**Emplacement** : `ReservationService.creerReservation()` — vérification `livre.getNoOfCopies() > 0`

Si le livre a encore des exemplaires disponibles (`noOfCopies > 0`), la réservation est refusée avec un message : *"RG-01 : On ne peut réserver qu'un livre indisponible."*

### RG-02 : Une seule réservation active par livre par adhérent
**Emplacement** : `ReservationService.creerReservation()` — appel `findByLivreBookIdAndAdherentUserIdAndStatutIn()`

On vérifie si l'adhérent a déjà une réservation EN_ATTENTE ou DISPONIBLE pour ce livre. Si oui, refus avec : *"RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre."*

### RG-03 : Maximum 3 réservations actives simultanées
**Emplacement** : `ReservationService.creerReservation()` — appel `countByAdherentUserIdAndStatutIn()`

On compte les réservations actives (EN_ATTENTE + DISPONIBLE) de l'adhérent. Si >= 3, refus avec : *"RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées."*

### RG-04 : dateExpiration = dateReservation + 7 jours
**Emplacement** : `ReservationService.creerReservation()` — calcul avec `Calendar`

```java
Date dateReservation = new Date();
Calendar calendar = Calendar.getInstance();
calendar.setTime(dateReservation);
calendar.add(Calendar.DAY_OF_MONTH, 7);
Date dateExpiration = calendar.getTime();
```

### RG-05 : Annulation possible uniquement si EN_ATTENTE ou DISPONIBLE
**Emplacement** : `ReservationService.annulerReservation()` — vérification du statut

Si le statut n'est ni EN_ATTENTE ni DISPONIBLE, refus avec : *"RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE."*

### RG-06 : État final (ANNULEE, EXPIREE, HONOREE) non modifiable
**Emplant** : `ReservationService.annulerReservation()` — vérification en premier

Si le statut est ANNULEE, EXPIREE ou HONOREE, refus avec : *"RG-06 : Une réservation [statut] ne peut plus changer d'état."*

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
