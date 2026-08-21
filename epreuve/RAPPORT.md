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
| `pom.xml` | **Modifié** (ajout springdoc-openapi-ui) |
| `WebSecurityConfiguration.java` | **Modifié** (ouverture des endpoints réservation + swagger) |
