# Pull Request : Module Réservation (Séance 2)

## Résumé
Ajout du module Réservation à la bibliothèque. Un adhérent peut réserver un livre indisponible et sera prévenu dès qu'un exemplaire revient.

## Architecture
- **Entité** : `Reservation` (ManyToOne → Books, Users)
- **Enum** : `ReservationStatut` (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)
- **DTO** : `ReservationRequest` (entrée), `ReservationResponse` (sortie)
- **Repository** : `ReservationRepository` (JpaRepository)
- **Service** : `ReservationService` (logique métier)
- **Controller** : `ReservationController` (5 endpoints REST)
- **Exceptions** : `BadRequestException` (400), `NotFoundException` (404), `ConflictException` (409)

## Endpoints
| Verbe | Chemin | Description |
|-------|--------|-------------|
| POST | `/api/reservations` | Créer une réservation (201) |
| GET | `/api/reservations` | Lister (filtrable par statut/adhérent) (200) |
| GET | `/api/reservations/{id}` | Consulter (200) |
| PATCH | `/api/reservations/{id}/annuler` | Annuler (200) |
| DELETE | `/api/reservations/{id}` | Supprimer (204) |
| GET | `/api/reservations/expirees` | Lister les expirées (bonus) (200) |

## Captures Swagger
> 📸 **À insérer** : capture d'écran de Swagger UI montrant les 6 endpoints avec leurs codes de retour.

## Règles de gestion

### RG-01 : Réserver qu'un livre indisponible
**Implémentée dans** `ReservationService.creer()` : vérifie `book.getNoOfCopies() > 0` → lance `ConflictException("RG-01 : Ce livre est disponible...")`

### RG-02 : Une seule réservation active par adhérent/livre
**Implémentée dans** `ReservationService.creer()` : compte les réservations actives via `reservationRepository.countByAdherentUserIdAndLivreBookIdAndStatutIn()` → si > 0 → `ConflictException("RG-02 : ...")`

### RG-03 : Max 3 réservations actives simultanées
**Implémentée dans** `ReservationService.creer()` : compte les réservations actives via `reservationRepository.countByAdherentUserIdAndStatutIn()` → si ≥ 3 → `ConflictException("RG-03 : ...")`

### RG-04 : dateExpiration = dateReservation + 7 jours
**Implémentée dans** `ReservationService.creer()` : `Calendar.add(DAY_OF_MONTH, 7)` côté serveur, jamais fourni par le client.

### RG-05 : Annulation uniquement si EN_ATTENTE ou DISPONIBLE
**Implémentée dans** `ReservationService.annuler()` : vérifie le statut actuel → si ANNULEE, EXPIREE ou HONOREE → `ConflictException("RG-05 : ...")`

### RG-06 : États terminaux immuables (ANNULEE, EXPIREE, HONOREE)
**Implémentée dans** `ReservationService.annuler()` : couverte par RG-05 — le seul endpoint de mutation de statut (`annuler`) bloque les états terminaux.

## Bonus
- **Test unitaire RG-03** : `ReservationServiceTest` avec 4 tests Mockito vérifiant la limite de 3 réservations
- **Endpoint réservations expirées** : `GET /api/reservations/expirees`
- **Passage auto en EXPIREE** : au listing, les réservations dont la date est dépassée passent automatiquement en EXPIREE
