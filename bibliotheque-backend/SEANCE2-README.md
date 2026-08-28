# Séance 2 — Module Réservation

## Auteur
- **Nom** : Clément Kengne
- **Branche** : feature/reservation-clement

---

## Architecture du module

```
entity/
├── Reservation.java           # Entité JPA
├── ReservationStatut.java     # Enum (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)
├── ReservationRequest.java    # DTO entrée (livreId + adherentId)
└── ReservationResponse.java   # DTO sortie

dao/
└── ReservationRepository.java # Repository avec requêtes custom

service/
└── ReservationService.java    # Logique métier RG-01 à RG-06

controller/
└── ReservationController.java # 5 endpoints REST

exceptions/
├── BadRequestException.java        # 400
├── NotFoundException.java          # 404
└── ReservationConflictException.java # 409
```

## Endpoints

| Méthode | Chemin | Rôle | Succès | Erreurs |
|---------|--------|------|--------|---------|
| POST | /api/reservations | Créer | 201 | 400, 404, 409 |
| GET | /api/reservations | Lister (filtrable) | 200 | — |
| GET | /api/reservations/{id} | Consulter | 200 | 404 |
| PATCH | /api/reservations/{id}/annuler | Annuler | 200 | 404, 409 |
| DELETE | /api/reservations/{id} | Supprimer | 204 | 404 |

## Règles de Gestion

| RG | Règle | Implémentation |
|----|-------|----------------|
| RG-01 | Réserver livre indisponible uniquement | `ReservationService.creer()` — vérifie `noOfCopies > 0` |
| RG-02 | Une seule réservation active par livre | `existsByAdherentUserIdAndLivreBookIdAndStatutIn()` |
| RG-03 | Max 3 réservations actives | `countByAdherentUserIdAndStatutIn()` ≥ 3 |
| RG-04 | dateExpiration = dateReservation + 7j | `Calendar.add(DATE, 7)` |
| RG-05 | Annulation si EN_ATTENTE/DISPONIBLE | `STATUTS_ACTIFS.contains()` |
| RG-06 | Statuts terminaux bloqués | `STATUTS_TERMINAUX.contains()` |

## Swagger
- URL : http://localhost:8082/swagger-ui/index.html
- JSON : http://localhost:8082/v3/api-docs

## Seed Data
| Réf. | Donnée | État |
|------|--------|------|
| L1 | Le Petit Prince | Disponible (3 copies) |
| L2 | L'Étranger | Emprunté par A3 |
| L3 | Les Misérables | Emprunté par A3 |
| L4 | Germinal | Emprunté par A3 |
| L5 | Madame Bovary | Emprunté par A3 |
| A1 | adherent1 | Réservataire principal |
| A2 | adherent2 | Saturera son quota |
| A3 | adherent3 | Emprunteur (L2-L5) |
