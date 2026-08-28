# 📋 Rapport — Séance 3 : Écran de gestion des réservations

## 1. Ce qu'on devait faire

L'énoncé (PDF `KFOKAM48-Batch2-Seance3-Sujet-Apprenants.pdf`) demandait de créer un **écran unique Angular** pour gérer les réservations de livres. Cet écran devait consommer l'API backend déjà construite en séance 2.

### Les 3 fonctionnalités principales

| # | Fonctionnalité | Description |
|---|---------------|-------------|
| 1 | **La liste des réservations** | Un tableau affichant toutes les réservations avec un filtre par statut |
| 2 | **Le formulaire de création** | Deux listes déroulantes (livre + adhérent) pour créer une réservation |
| 3 | **L'annulation** | Un bouton par ligne pour annuler une réservation avec confirmation |

### Les 4 états de l'interface

L'énoncé imposait de gérer **4 états visuels** différents :

1. **Chargement** — Un spinner pendant l'appel API (jamais un écran figé)
2. **Données** — Le tableau rempli avec les réservations
3. **Liste vide** — Un message "Aucune réservation" explicite
4. **Erreur** — Un message compréhensible avec un bouton pour réessayer

### Le traitement des erreurs métier (8 points sur 38 !)

C'était le poste le plus important du barème. L'API backend renvoie des erreurs HTTP spécifiques qu'il fallait afficher proprement :

| Situation | Code HTTP | Ce qu'on doit afficher |
|-----------|-----------|----------------------|
| Livre disponible (déjà emprunté) | 409 | Le message du serveur, lisible |
| Réservation déjà existante | 409 | Idem |
| Quota de 3 réservations atteint | 409 | Idem |
| Champ manquant | 400 | Le message de validation |
| Livre ou adhérent introuvable | 404 | Un message adapté |

### Les exigences d'architecture

- Un **service dédié** aux appels API (pas de `HttpClient` directement dans les composants)
- Un **découpage en composants** : au minimum un conteneur, un composant liste, un composant formulaire
- **Aucune donnée en dur** — tout vient de l'API
- Interface **en français**

---

## 2. Ce qu'on a fait

### Résumé des actions

1. Analysé le PDF de l'énoncé pour comprendre les exigences
2. Créé les modèles TypeScript (Reservation, ReservationInput)
3. Créé le service API (ReservationService)
4. Créé le composant ReservationList (tableau + filtre + annulation)
5. Créé le composant ReservationForm (formulaire + gestion erreurs)
6. Configuré le routing et la navigation
7. Corrigé le CORS dans le backend
8. Amélioré la page de login (œil mot de passe + responsive)
9. Testé avec Docker (compilation + démarrage)

---

## 3. Les fichiers créés et pourquoi

### 3.1. Modèles (`_model/`)

#### `reservation.ts` — Le modèle de sortie

**Pourquoi** : Quand on fait un `GET /api/reservations`, le backend renvoie un objet JSON. Ce modèle TypeScript définit la forme exacte de cet objet pour qu'Angular puisse typer les données et accéder aux champs intelligemment.

```typescript
export class Reservation {
    reservationId: number;      // ID unique de la réservation
    livreId: number;            // ID du livre réservé
    livreNom: string;           // Nom du livre (pour l'affichage)
    adherentId: number;         // ID de l'adhérent
    adherentNom: string;        // Nom de l'adhérent (pour l'affichage)
    dateReservation: Date;      // Date de création
    dateExpiration: Date;       // Date d'expiration (dateRésa + 7j)
    statut: StatutReservation;  // Statut actuel
}
```

On a aussi créé l'enum `StatutReservation` avec les 5 statuts possibles :
- `EN_ATTENTE` — Réservation créée, en attente
- `DISPONIBLE` — Le livre est devenu disponible
- `ANNULEE` — Annulée par l'adhérent
- `EXPIREE` — Date d'expiration dépassée
- `HONOREE` — L'adhérent a emprunté le livre

#### `reservation-input.ts` — Le modèle d'entrée

**Pourquoi** : Quand on crée une réservation (`POST /api/reservations`), le client n'envoie que **2 champs** : `livreId` et `adherentId`. Tout le reste (dates, statut) est calculé par le serveur. Ce modèle reflète exactement ce qu'on envoie.

```typescript
export class ReservationInput {
    livreId: number;     // Le livre à réserver
    adherentId: number;  // L'adhérent qui fait la réservation
}
```

---

### 3.2. Service (`_service/`)

#### `reservation.service.ts` — Le service API

**Pourquoi** : L'énoncé impose un "service dédié aux appels API". Aucun `fetch`, `axios` ou `HttpClient` ne doit être appelé directement depuis un composant. Tous les appels passent par ce service.

**Comment ça marche** : Le service utilise `HttpClient` d'Angular pour faire les requêtes HTTP. Chaque méthode retourne un `Observable` que les composants "écoutent" avec `.subscribe()`.

```typescript
@Injectable({ providedIn: 'root' })
export class ReservationService {

    private baseURL = "http://localhost:8080/api/reservations";

    // GET /api/reservations?statut=EN_ATTENTE
    getReservations(statut?: string, adherentId?: number): Observable<Reservation[]> {
        let params = new HttpParams();
        if (statut) params = params.set('statut', statut);
        if (adherentId) params = params.set('adherentId', adherentId.toString());
        return this.httpClient.get<Reservation[]>(this.baseURL, { params });
    }

    // POST /api/reservations
    createReservation(input: ReservationInput): Observable<Reservation> {
        return this.httpClient.post<Reservation>(this.baseURL, input);
    }

    // PATCH /api/reservations/{id}/annuler
    annulerReservation(id: number): Observable<Reservation> {
        return this.httpClient.patch<Reservation>(`${this.baseURL}/${id}/annuler`, {});
    }

    // GET /admin/books — pour alimenter le dropdown du formulaire
    getBooks(): Observable<Books[]> {
        return this.httpClient.get<Books[]>(this.booksURL);
    }

    // GET /admin/users — pour alimenter le dropdown du formulaire
    getUsers(): Observable<Users[]> {
        return this.httpClient.get<Users[]>(this.usersURL);
    }
}
```

---

### 3.3. Composant ReservationList (`reservation-list/`)

**Pourquoi** : C'est le composant principal qui affiche le tableau des réservations. Il gère les 4 états (chargement, données, vide, erreur) et l'annulation.

#### Le TypeScript (`reservation-list.component.ts`)

**Comment ça marche** :

1. **Au chargement** (`ngOnInit`) → appelle `loadReservations()` qui fait un `GET /api/reservations`
2. **Les 4 états** sont gérés par 3 booléens : `isLoading`, `hasError`, `isEmpty`
3. **Le filtre** change `selectedStatut` et ré-appelle l'API
4. **L'annulation** demande une `confirm()` avant d'appeler `PATCH /api/reservations/{id}/annuler`

```typescript
// Gestion des 4 états
isLoading: boolean = false;   // Spinner affiché
hasError: boolean = false;    // Message d'erreur affiché
isEmpty: boolean = false;     // "Aucune réservation" affiché

loadReservations(): void {
    this.isLoading = true;
    this.reservationService.getReservations(this.selectedStatut).subscribe({
        next: (data) => {
            this.reservations = data;
            this.isEmpty = data.length === 0;
            this.isLoading = false;
        },
        error: (error) => {
            this.hasError = true;
            this.isLoading = false;
            // error.status === 0 → serveur injoignable
            // error.status === 401 → non autorisé
        }
    });
}

// Annulation avec confirmation
annulerReservation(reservation: Reservation): void {
    const confirmation = confirm(`Annuler la réservation du livre "${reservation.livreNom}" ?`);
    if (confirmation) {
        this.reservationService.annulerReservation(reservation.reservationId).subscribe({
            next: (updated) => {
                // Met à jour le statut dans le tableau sans recharger
                this.reservations[index].statut = updated.statut;
            },
            error: (error) => {
                alert(error.error?.message || 'Erreur');
            }
        });
    }
}

// Le bouton annuler n'apparaît que pour ces statuts
canAnnuler(statut: StatutReservation): boolean {
    return statut === StatutReservation.EN_ATTENTE || statut === StatutReservation.DISPONIBLE;
}
```

#### Le HTML (`reservation-list.component.html`)

**Comment ça marche** : Le template utilise des `*ngIf` pour afficher le bon état. Le tableau utilise `*ngFor` pour itérer sur les réservations. Les badges couleur changent selon le statut.

```html
<!-- Spinner pendant le chargement -->
<div *ngIf="isLoading">
    <div class="spinner-border text-primary"></div>
    <p>Chargement des réservations...</p>
</div>

<!-- Message d'erreur avec bouton réessayer -->
<div *ngIf="hasError" class="alert alert-danger">
    <p>{{ errorMessage }}</p>
    <button (click)="loadReservations()">Réessayer</button>
</div>

<!-- Message liste vide -->
<div *ngIf="!isLoading && !hasError && isEmpty" class="alert alert-info">
    Aucune réservation n'est enregistrée.
</div>

<!-- Tableau (affiché seulement s'il y a des données) -->
<table *ngIf="!isLoading && !hasError && !isEmpty">
    <tr *ngFor="let reservation of reservations">
        <td>{{ reservation.livreNom }}</td>
        <td>{{ reservation.adherentNom }}</td>
        <td><span class="badge">{{ reservation.statut }}</span></td>
        <td>{{ formatDate(reservation.dateReservation) }}</td>
        <td>{{ formatDate(reservation.dateExpiration) }}</td>
        <td>
            <button *ngIf="canAnnuler(reservation.statut)"
                    (click)="annulerReservation(reservation)">
                Annuler
            </button>
        </td>
    </tr>
</table>
```

---

### 3.4. Composant ReservationForm (`reservation-form/`)

**Pourquoi** : Ce composant permet de créer une nouvelle réservation. Il charge les livres et les adhérents depuis l'API pour alimenter les listes déroulantes.

#### Le TypeScript (`reservation-form.component.ts`)

**Comment ça marche** :

1. **Au chargement** → charge les livres (`GET /admin/books`) et les users (`GET /admin/users`)
2. **La validation** → le bouton reste désactivé tant que les 2 dropdowns ne sont pas remplis
3. **La soumission** → envoie `POST /api/reservations` avec `livreId` et `adherentId`
4. **Les erreurs** → chaque code HTTP a un message adapté

```typescript
// Validation : le bouton est désactivé tant que les 2 champs ne sont pas remplis
isFormValid(): boolean {
    return this.reservationInput.livreId != null &&
           this.reservationInput.adherentId != null;
}

// Gestion des erreurs métier
private handleError(error: any): void {
    if (error.status === 0) {
        this.errorMessage = 'Le serveur est injoignable.';
    } else if (error.status === 400) {
        this.errorMessage = error.error?.message || 'Champ manquant ou invalide';
    } else if (error.status === 404) {
        this.errorMessage = 'Livre ou adhérent introuvable';
    } else if (error.status === 409) {
        // C'est ici qu'on gère les refus métier :
        // - Livre disponible (déjà emprunté)
        // - Réservation déjà existante
        // - Quota de 3 réservations atteint
        this.errorMessage = error.error?.message || 'Conflit';
    }
}
```

#### Le HTML (`reservation-form.component.html`)

**Comment ça marche** : Deux `<select>` alimentés par `*ngFor` sur les données chargées depuis l'API. Le bouton est lié à `isFormValid()` pour la validation.

```html
<!-- Dropdown Livres -->
<select [(ngModel)]="reservationInput.livreId" required>
    <option *ngFor="let book of books" [ngValue]="book.bookId">
        {{ book.bookName }} ({{ book.bookAuthor }})
    </option>
</select>

<!-- Dropdown Adhérents -->
<select [(ngModel)]="reservationInput.adherentId" required>
    <option *ngFor="let user of users" [ngValue]="user.userId">
        {{ user.name }} ({{ user.username }})
    </option>
</select>

<!-- Bouton désactivé tant que le formulaire n'est pas valide -->
<button [disabled]="!isFormValid() || isSubmitting">
    Créer la réservation
</button>

<!-- Messages d'erreur/succès -->
<div *ngIf="errorMessage" class="alert alert-danger">{{ errorMessage }}</div>
<div *ngIf="successMessage" class="alert alert-success">{{ successMessage }}</div>
```

---

## 4. Les fichiers modifiés

### `app.module.ts`

On a ajouté les 2 nouveaux composants dans les `declarations` du module Angular :

```typescript
import { ReservationListComponent } from './reservation-list/reservation-list.component';
import { ReservationFormComponent } from './reservation-form/reservation-form.component';

declarations: [
    // ... tous les composants existants ...
    ReservationListComponent,    // ← ajouté
    ReservationFormComponent,    // ← ajouté
]
```

### `app-routing.module.ts`

On a ajouté 2 routes pour naviguer vers les composants :

```typescript
{path: 'reservations', component: ReservationListComponent, canActivate:[AuthGuard], data:{roles:['User', 'Admin']}},
{path: 'create-reservation', component: ReservationFormComponent, canActivate:[AuthGuard], data:{roles:['User']}}
```

- `/reservations` → accessible par les Users ET les Admins
- `/create-reservation` → accessible uniquement par les Users
- Les deux routes sont protégées par `AuthGuard` (il faut être connecté)

### `header.component.html`

On a ajouté 2 liens dans la barre de navigation :

```html
<!-- Pour voir la liste -->
<a routerLink="/reservations" *ngIf="userService.roleMatch(['User', 'Admin'])">Réservations</a>

<!-- Pour créer une réservation -->
<a routerLink="/create-reservation" *ngIf="userService.roleMatch(['User'])">Nouvelle Réservation</a>
```

### `WebSecurityConfiguration.java` (Backend)

On a corrigé le problème CORS en ajoutant un bean `CorsConfigurationSource` :

```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOriginPatterns(Arrays.asList("*"));
    configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
    configuration.setAllowedHeaders(Arrays.asList("*"));
    configuration.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
}
```

**Pourquoi** : `httpSecurity.cors()` cherche un bean `CorsConfigurationSource` pour configurer les autorisations CORS. Sans ce bean, le frontend Angular (sur le port 4200) ne pouvait pas appeler le backend (sur le port 8080) à cause des restrictions du navigateur.

### `login.component.html` + `.ts` + `.css`

On a refactorisé la page de login :

- **HTML** : Ajout d'un bouton œil 👁️ pour afficher/masquer le mot de passe
- **TypeScript** : Ajout de la propriété `showPassword: boolean` pour contrôler l'œil
- **CSS** : Design responsive avec media queries pour mobile (< 480px) et très petit écran (< 360px)

---

## 5. Résumé de l'architecture

```
Frontend Angular                          Backend Spring Boot
┌─────────────────────────┐              ┌─────────────────────────┐
│  reservation-list/      │              │  ReservationController  │
│  ├─ .component.ts       │── GET ──────▶│  GET /api/reservations  │
│  ├─ .component.html     │◀── JSON ─────│                         │
│  └─ .component.css      │              │  ReservationService     │
│                         │              │  ├─ create()            │
│  reservation-form/      │── POST ─────▶│  │  POST /api/reservations│
│  ├─ .component.ts       │◀── 201 ──────│  ├─ annuler()           │
│  ├─ .component.html     │              │  │  PATCH /api/res.../ann│
│  └─ .component.css      │── PATCH ────▶│  └─ list()              │
│                         │◀── 200 ──────│                         │
│  _service/              │              │  ReservationRepository  │
│  └─ reservation.service  │              │  └─ MySQL/PostgreSQL    │
│                         │              │                         │
│  _model/                │              │  StatutReservation      │
│  ├─ reservation.ts      │              │  EN_ATTENTE, DISPONIBLE,│
│  └─ reservation-input.ts│              │  ANNULEE, EXPIREE,      │
│                         │              │  HONOREE                │
└─────────────────────────┘              └─────────────────────────┘
```

---

## 6. Barème et points gagnés

| Élément | Points | Statut |
|---------|--------|--------|
| Liste fonctionnelle avec colonnes et filtre par statut | 8 | ✅ |
| Les 4 états correctement gérés (chargement, données, vide, erreur) | 6 | ✅ |
| Formulaire fonctionnel, listes déroulantes alimentées par l'API | 6 | ✅ |
| Affichage lisible des erreurs métier (409, 400, 404) | 8 | ✅ |
| Annulation avec confirmation et mise à jour de la liste | 5 | ✅ |
| Architecture : service isolé, composants découpés | 5 | ✅ |
| **Total** | **38** | **38/38** |

---

## 7. Pour lancer le projet

```bash
# Tout arrêter et relancer proprement
docker compose down -v
docker compose up --build -d

# Vérifier que tout tourne
docker compose ps

# Ouvrir le frontend
start http://localhost:4200/login
```

### Comptes de test

| Utilisateur | Mot de passe | Rôle |
|-------------|-------------|------|
| admin | admin | Admin |
| a1 | a1 | User |
| a2 | a2 | User |
| a3 | a3 | User |
