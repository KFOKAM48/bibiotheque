# Captures des tests — Module Réservation (Séance 2)

> Tests effectués via Swagger UI et curl sur `http://localhost:8080`

---

## POST /api/reservations — Créer

### ✅ TEST 1 : Créer une réservation → HTTP 201
**Requête :**
```json
POST /api/reservations
{"livreId":1, "adherentId":1}
```
**Réponse :**
```json
{
    "reservationId": 3,
    "livreId": 1,
    "livreNom": "Le Petit Prince",
    "adherentId": 1,
    "adherentNom": "Administrateur",
    "dateReservation": "2026-08-21T12:14:36.376+00:00",
    "dateExpiration": "2026-08-28T12:14:36.376+00:00",
    "statut": "EN_ATTENTE"
}
```
> RG-04 vérifié : dateExpiration = dateReservation + 7 jours ✅

### ✅ TEST 2 : Sans livreId → HTTP 400
```json
{"adherentId":1}
→ "Champ obligatoire manquant : livreId"
```

### ✅ TEST 3 : Sans adherentId → HTTP 400
```json
{"livreId":1}
→ "Champ obligatoire manquant : adherentId"
```

### ✅ TEST 4 : Corps vide → HTTP 400
```json
{}
→ "Champs obligatoires manquants : livreId et adherentId"
```

### ✅ TEST 5 : Livre inexistant → HTTP 404
```json
{"livreId":999, "adherentId":1}
→ "Livre avec id 999 introuvable."
```

### ✅ TEST 6 : Adhérent inexistant → HTTP 404
```json
{"livreId":1, "adherentId":999}
→ "Adhérent avec id 999 introuvable."
```

---

## Règles de gestion

### ✅ TEST 7 : RG-01 — Réserver un livre disponible → HTTP 409
```json
{"livreId":2, "adherentId":1}   // 1984 a 3 copies = disponible
→ "RG-01 : Ce livre est disponible (3 exemplaire(s)), réservation refusée."
```

### ✅ TEST 8 : RG-02 — Réservation active existante → HTTP 409
```json
{"livreId":1, "adherentId":1}   // déjà réservé en TEST 1
→ "RG-02 : Vous avez déjà une réservation active pour ce livre."
```

### ✅ TEST 10 : RG-03 — 3ème réservation autorisée → HTTP 201
```json
{"livreId":4, "adherentId":1}   // 3ème réservation = OK
→ reservationId: 5, statut: EN_ATTENTE
```

### ✅ TEST 11 : RG-03 — 4ème réservation refusée → HTTP 409
```json
{"livreId":5, "adherentId":1}   // 4ème réservation
→ "RG-03 : Vous avez déjà 3 réservations actives. Impossible d'en ajouter une."
```

---

## GET /api/reservations

### ✅ TEST 12 : Lister toutes les réservations → HTTP 200
Retourne 3 réservations (après TEST 1, 9, 10).

### ✅ TEST 13 : Filtrer par statut → HTTP 200
```
GET /api/reservations?statut=EN_ATTENTE
→ 3 réservations EN_ATTENTE
```

### ✅ TEST 14 : Consulter par ID → HTTP 200
```
GET /api/reservations/3
→ Détails de la réservation Le Petit Prince
```

### ✅ TEST 15 : ID inexistant → HTTP 404
```
GET /api/reservations/999
→ "Réservation avec id 999 introuvable."
```

---

## PATCH /api/reservations/{id}/annuler

### ✅ TEST 16 : Annuler une réservation EN_ATTENTE → HTTP 200 (RG-05)
```
PATCH /api/reservations/3/annuler
→ statut: "ANNULEE"
```

### ✅ TEST 17 : Annuler une réservation déjà annulée → HTTP 409 (RG-06)
```
PATCH /api/reservations/3/annuler
→ "RG-05 : Annulation impossible. Le statut actuel est ANNULEE."
```

---

## DELETE /api/reservations/{id}

### ✅ TEST 18 : Supprimer une réservation → HTTP 204
```
DELETE /api/reservations/4
→ 204 No Content
```

### ✅ TEST 19 : Supprimer une réservation inexistante → HTTP 404
```
DELETE /api/reservations/4 (déjà supprimée)
→ "Réservation avec id 4 introuvable."
```

---

## Bonus

### ✅ TEST 20 : Lister les réservations expirées → HTTP 200
```
GET /api/reservations/expirees
→ [] (aucune réservation expirée pour l'instant)
```

---

## Récapitulatif

| Test | Endpoint | Résultat attendu | Résultat obtenu | Règle |
|------|----------|-------------------|-----------------|-------|
| 1 | POST /api/reservations | 201 | ✅ 201 | — |
| 2 | POST (sans livreId) | 400 | ✅ 400 | Validation |
| 3 | POST (sans adherentId) | 400 | ✅ 400 | Validation |
| 4 | POST (vide) | 400 | ✅ 400 | Validation |
| 5 | POST (livre inexistant) | 404 | ✅ 404 | — |
| 6 | POST (adherent inexistant) | 404 | ✅ 404 | — |
| 7 | POST (livre dispo) | 409 | ✅ 409 | RG-01 |
| 8 | POST (même livre) | 409 | ✅ 409 | RG-02 |
| 9 | POST (2ème résa) | 201 | ✅ 201 | — |
| 10 | POST (3ème résa) | 201 | ✅ 201 | RG-03 |
| 11 | POST (4ème résa) | 409 | ✅ 409 | RG-03 |
| 12 | GET /api/reservations | 200 | ✅ 200 | — |
| 13 | GET ?statut=EN_ATTENTE | 200 | ✅ 200 | — |
| 14 | GET /api/reservations/3 | 200 | ✅ 200 | — |
| 15 | GET /api/reservations/999 | 404 | ✅ 404 | — |
| 16 | PATCH /annuler | 200 | ✅ 200 | RG-05 |
| 17 | PATCH annuler (déjà annulée) | 409 | ✅ 409 | RG-06 |
| 18 | DELETE /api/reservations/4 | 204 | ✅ 204 | — |
| 19 | DELETE (inexistant) | 404 | ✅ 404 | — |
| 20 | GET /expirees | 200 | ✅ 200 | Bonus |

**20/20 tests réussis** ✅
