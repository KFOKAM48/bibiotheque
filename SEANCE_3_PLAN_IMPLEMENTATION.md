# Plan d'implémentation — Séance 3

> **Statut : aucune ligne de code n'a été écrite.** Ce document est un audit et un plan,
> soumis à validation avant implémentation.

Convention de notation employée ci-dessous :
`CONFORME` / `PARTIELLEMENT CONFORME` / `NON PRÉSENT DANS LE CODE ANALYSÉ`.

Les codes HTTP, corps JSON et en-têtes cités ont été **relevés en exécutant les requêtes**
contre la pile Docker en service (`http://localhost:8090`, conteneurs `healthy` au moment
de l'audit). Ils ne sont pas déduits de la documentation OpenAPI, qui diverge par endroits
du comportement réel (voir `bibliotheque-backend/qa/curl-reference.md`).

---

## 1. Résumé de l'audit

**Le backend est prêt. Le frontend est vide.**

Le module Réservation côté serveur couvre déjà, et correctement, l'intégralité de ce que la
Séance 3 exige : les cinq routes, les six règles de gestion, et surtout une **enveloppe
d'erreur uniforme portant un message métier lisible** pour 400 / 404 / 409 — précisément le
poste à 8 points du barème. Rien n'est à modifier côté backend pour réussir l'épreuve.

Côté Angular, en revanche, **tout est à construire** : il n'existe ni modèle, ni service, ni
composant, ni route de réservation. Plus gênant, le frontend existant n'offre **aucun pattern
réutilisable** pour les quatre états exigés : recherche exhaustive de `loading`, `isLoading`,
`spinner`, `errorMessage`, `confirm(`, `modal`, `badge`, `<select` dans `src/app/` — **zéro
occurrence**. Les composants actuels appellent l'API et se contentent d'un `console.log` dans
la branche d'erreur (`create-book.component.ts:26`, `login.component.ts:39`,
`borrow-book.component.ts:46`). Le squelette de gestion d'états est donc à écrire de zéro.

Trois constats structurants sont ressortis de l'audit :

1. **L'écran doit être une route `Admin`.** `GET /admin/users`, seule source possible pour la
   liste déroulante des adhérents, est annoté `@PreAuthorize("hasRole('Admin')")` et répond
   **403** à un adhérent (relevé réel). Un écran ouvert au rôle `User` aurait une liste
   déroulante morte.
2. **L'intercepteur HTTP redirige sur 401 et 403** (`auth.interceptor.ts:27-31`). Toute erreur
   de ces deux familles fait quitter l'écran au lieu d'afficher un message. Sans précaution,
   une session expirée en pleine démonstration renvoie sur `/login` sans explication.
3. **La panne serveur ne se présente pas de la même façon selon le mode de lancement.** En
   `ng serve`, backend arrêté ⇒ `status === 0`. En Docker, nginx relaie `/api/` et renvoie un
   **502 avec un corps HTML**. Les deux formes doivent être traitées, sans quoi le test
   explicitement prévu par l'épreuve échoue dans l'un des deux modes.

Deux réserves matérielles pour la démonstration : il n'existe que **trois** livres épuisés
alors qu'il en faut **quatre** pour dépasser le quota RG-03, et les deux réservations en base
**expirent le 2026-08-28 à 11:04 UTC**.

---

## 2. Architecture actuelle

```
bibiotheque/
├── docker-compose.yml          db (PG 17) + adminer + backend + frontend(nginx)
├── .env                        BACKEND_PORT=8090, FRONTEND_PORT=4200, DB_PORT=5433
├── bibliotheque-backend/       Spring Boot 3, Java 17+, Flyway, JWT
└── bibliotheque-frontend/      Angular 22.1.2, NgModule, Bootstrap 5
```

| Mode | URL frontend | Chemin des appels API |
|---|---|---|
| `ng serve` | `http://localhost:4200` | `environment.apiUrl = 'http://localhost:8080'` → appel direct, **CORS actif** |
| Docker | `http://localhost:4200` | `environment.prod.apiUrl = '/api'` → nginx `proxy_pass http://backend:8080/`, **même origine** |

Le préfixe `/api` de nginx est retiré par le slash final du `proxy_pass`. Pour les
réservations, l'URL construite est `/api` + `/api/reservations` = `/api/api/reservations`,
que nginx relaie en `/api/reservations`. **Le montage est correct**, mais il faut le savoir
avant de « corriger » un double `/api` qui n'en est pas un.

---

## 3. Backend existant

### Endpoints

Tous relevés par exécution réelle. Jeton obligatoire sur toutes les routes ci-dessous.

#### `GET /api/reservations` — CONFORME

`ReservationController.listReservations` (ligne 56)

| | |
|---|---|
| Paramètres | `statut` (optionnel, valeur de `ReservationStatut`), `adherentId` (optionnel, `Integer`) |
| Corps | aucun |
| Succès | `200` + tableau JSON de `ReservationResponse` |
| Codes | `200`, `400` (statut hors énumération), `401` (sans jeton), `403` (adhérent réclamant la liste d'un autre) |

Réponse réellement observée :

```json
[
  {
    "reservationId": 3,
    "livreId": 302,
    "livreNom": "toto",
    "adherentId": 2,
    "adherentNom": "Lecteur de demonstration",
    "dateReservation": "2026-08-21T11:04:20.165Z",
    "dateExpiration": "2026-08-28T11:04:20.165Z",
    "statut": "EN_ATTENTE"
  }
]
```

Les dates sortent en **ISO 8601 UTC**, directement consommables par le `DatePipe` d'Angular.
(À noter : `Borrow` sérialise ses dates en `dd-MM-yyyy` via `@JsonFormat` — les deux modules
ne suivent pas la même convention, mais seul `Reservation` nous concerne ici.)

Restriction portée par `AppelantCourant.restreindreAuxSiens` : un administrateur voit tout ;
un adhérent ne voit que les siennes, même sans passer de filtre. **Vérifié** : sous jeton
`A1`, `GET /api/reservations` renvoie `200 []`.

#### `POST /api/reservations` — CONFORME

`ReservationController.createReservation` (ligne 42)

| | |
|---|---|
| Corps | `{"livreId": <int>, "adherentId": <int>}` |
| Succès | `201` + un `ReservationResponse` |
| Codes | `201`, `400`, `401`, `403`, `404`, `409` |

Statut et dates sont imposés par le serveur ; un `statut` injecté dans le corps est ignoré.

#### `PATCH /api/reservations/{id}/annuler` — CONFORME

`ReservationController.annulerReservation` (ligne 84). Succès `200` + le `ReservationResponse`
mis à jour, `statut = "ANNULEE"`. Codes : `200`, `401`, `403`, `404`, `409`.

**Le préflight CORS a été testé** depuis l'origine `http://localhost:4200` :

```
Access-Control-Allow-Methods: GET,POST,PUT,DELETE,PATCH
```

`PATCH` passe. C'est contre-intuitif à la lecture de `CorsConfiguration.java:22`, qui ne
déclare que `GET, POST, PUT, DELETE` : c'est le `@CrossOrigin` posé sur le contrôleur
(ligne 21) qui, combiné à la configuration globale, ajoute la méthode réellement supportée
par le point d'entrée. **Le point est clos, mais il méritait d'être vérifié plutôt que
supposé dans un sens ou dans l'autre** — c'eût été un blocage total de l'annulation.

#### `GET /api/reservations/{id}` et `DELETE /api/reservations/{id}` — CONFORME, hors périmètre

Non requis par la Séance 3.

#### `GET /admin/books` — CONFORME

`BooksController.getAllBooks` (ligne 36). **Seule route du groupe `/admin/books` sans
`@PreAuthorize`** : un jeton valide suffit, quel que soit le rôle. Réponse :

```json
[{"bookId": 102, "bookName": "Les Soleils des independances", "bookAuthor": "Ahmadou Kourouma", "bookGenre": "Roman", "noOfCopies": 0}]
```

#### `GET /admin/users` — CONFORME MAIS RESTREINT AU RÔLE ADMIN

`AdminController.getAllUsers` (ligne 64), annoté `@PreAuthorize("hasRole('Admin')")`.
**Vérifié** : sous jeton `A1` (rôle `User`) ⇒ `403`.

```json
[{"userId": 2, "username": "lecteur", "name": "Lecteur de demonstration",
  "password": "$2a$10$D.Uwc5...", "role": [{"roleId": 2, "roleName": "User"}]}]
```

Deux conséquences :

- **l'écran de réservation doit être une route `Admin`** (voir écart BLOQUANT-1) ;
- la réponse **contient l'empreinte BCrypt du mot de passe**. Le frontend ne doit
  évidemment rien en afficher ; la fuite elle-même est un défaut serveur hors périmètre de
  cette séance, signalé en AMÉLIORATION-3.

Il n'existe **aucun endpoint qui liste uniquement les adhérents** (rôle `User`) :
`NON PRÉSENT DANS LE CODE ANALYSÉ`. Le filtrage devra se faire côté client.

### Modèles

| Classe | Fichier | Champs |
|---|---|---|
| `ReservationRequest` | `entity/ReservationRequest.java` | `livreId`, `adherentId` |
| `ReservationResponse` | `entity/ReservationResponse.java` | `reservationId`, `livreId`, `livreNom`, `adherentId`, `adherentNom`, `dateReservation`, `dateExpiration`, `statut` |
| `ReservationStatut` | `entity/ReservationStatut.java` | `EN_ATTENTE`, `DISPONIBLE`, `ANNULEE`, `EXPIREE`, `HONOREE` |
| `Books` | `entity/Books.java` | `bookId`, `bookName`, `bookAuthor`, `bookGenre`, `noOfCopies` |
| `Users` | `entity/Users.java` | `userId`, `username`, `name`, `password`, `role` |

`ReservationResponse` porte déjà **`livreNom` et `adherentNom`** : les deux premières
colonnes exigées par la consigne sont servies directement, sans jointure côté client.
C'est le point qui simplifie le plus la Séance 3.

### Règles métier

Constatées dans `service/ReservationService.java`, décrites telles qu'implémentées.

| Règle | Emplacement | Comportement réel |
|---|---|---|
| **RG-01** | lignes 77-80 | Refuse la réservation si `noOfCopies != null && noOfCopies > 0`. Un livre à `noOfCopies = null` ou négatif est donc réservable. → `409` |
| **RG-02** | lignes 83-89 | Une seule réservation *active* (`EN_ATTENTE` ou `DISPONIBLE`) par adhérent et par livre. → `409` |
| **RG-03** | lignes 92-97 | Maximum `3` réservations actives simultanées par adhérent. → `409` |
| **RG-04** | lignes 107-111 | `dateExpiration = dateReservation + 7 jours`, calculée serveur. Balayage vers `EXPIREE` par `ReservationExpirationScheduler` toutes les **15 min** (`intervalle-ms = 900000`, délai initial 60 s), **plus** un rattrapage ciblé sur l'adhérent à chaque création (ligne 74) |
| **RG-05** | lignes 166-169 | Annulation permise depuis `EN_ATTENTE` ou `DISPONIBLE` uniquement |
| **RG-06** | lignes 158-163 | `ANNULEE`, `EXPIREE`, `HONOREE` sont des états terminaux. Testé **avant** RG-05, c'est donc le message RG-06 qui sort sur une réservation déjà annulée. → `409` |
| Statut initial | ligne 113 | Toujours `EN_ATTENTE` |
| Passage à `DISPONIBLE` | `signalerRetour`, lignes 232-248 | Écrit **uniquement** au retour d'un exemplaire (`PUT /borrow`), au profit du premier réservataire de la file |
| `HONOREE` | — | **Jamais écrit.** `grep setStatut src/main/` ne retourne que `EN_ATTENTE`, `ANNULEE`, `EXPIREE`, `DISPONIBLE` |

### Gestion des erreurs

`exceptions/GlobalExceptionHandler.java`, un `@ControllerAdvice` à trois entrées :

| Exception levée | Statut | Fichier |
|---|---:|---|
| `IllegalArgumentException` | `400` | ligne 15 |
| `NotFoundException` | `404` | ligne 21 |
| `BusinessRuleException` | `409` | ligne 27 |

Enveloppe produite (`build`, ligne 32) :

```json
{"status": "409", "message": "<message métier>"}
```

`status` est une **chaîne**, pas un entier — sans importance, le frontend lira `message`.

Relevé exhaustif exécuté pendant l'audit :

| Requête | Réponse réelle |
|---|---|
| `POST` sans `livreId` | `400` `{"message":"Le champ livreId est obligatoire.","status":"400"}` |
| `POST` sans `adherentId` | `400` `{"message":"Le champ adherentId est obligatoire.","status":"400"}` |
| `POST` livre `999999` | `404` `{"message":"Livre avec l'id 999999 introuvable.","status":"404"}` |
| `POST` adhérent `999999` | `404` `{"message":"Utilisateur avec l'id 999999 introuvable.","status":"404"}` |
| `POST` sur livre en stock | `409` `{"message":"RG-01 : le livre \"L2\" est disponible, il ne peut pas être réservé.","status":"409"}` |
| `POST` en doublon | `409` `{"message":"RG-02 : cet adhérent a déjà une réservation active sur ce livre.","status":"409"}` |
| `PATCH /999999/annuler` | `404` `{"message":"Réservation avec l'id 999999 introuvable.","status":"404"}` |
| `GET ?statut=NIMPORTEQUOI` | `400` `{"message":"No enum constant com.ibizabroker.bibliotheque.entity.ReservationStatut.NIMPORTEQUOI","status":"400"}` |
| `GET` sans jeton | `401` `{"timestamp":"...","status":401,"error":"Unauthorized","path":"/api/reservations"}` |
| `GET /admin/users` sous jeton `User` | `403` `{"timestamp":"...","status":403,"error":"Forbidden","path":"/admin/users"}` |

**Les six situations exigées par la Séance 3 sont couvertes, avec un message métier
exploitable tel quel.** C'est le point le plus favorable de tout l'audit : les 8 points du
barème ne dépendent que du travail frontend.

Deux réserves :

- `401` et `403` sortent par le mécanisme d'erreur **par défaut de Spring**, pas par le
  `@ControllerAdvice` : enveloppe différente, **sans champ `message`**. L'extracteur frontend
  doit gérer les deux formes.
- Le `400` sur statut hors énumération expose un nom de classe interne. Sans conséquence
  pratique : le frontend n'enverra que des valeurs de l'énumération.

### Points conformes

- Les cinq routes nécessaires existent et répondent — `CONFORME`.
- `livreNom` / `adherentNom` déjà présents dans la réponse — `CONFORME`.
- Enveloppe d'erreur uniforme avec message métier pour 400/404/409 — `CONFORME`.
- Filtrage par statut côté serveur — `CONFORME`.
- Préflight CORS `PATCH` fonctionnel — `CONFORME` (vérifié empiriquement).
- Dates ISO 8601 exploitables par `DatePipe` — `CONFORME`.

### Points manquants

- Endpoint listant les seuls adhérents (rôle `User`) — `NON PRÉSENT DANS LE CODE ANALYSÉ`.
  Contournement client, pas de modification backend requise.
- Enveloppe d'erreur homogène sur 401/403 — `PARTIELLEMENT CONFORME`. Contournement client.
- Aucun chemin d'écriture vers `HONOREE` — `NON PRÉSENT DANS LE CODE ANALYSÉ`. Sans impact :
  la consigne exige l'entrée de filtre, pas la capacité de produire le statut.

---

## 4. Frontend existant

### Architecture

- Angular **22.1.2** (relevé dans `node_modules/@angular/core/package.json`), Node 24.20.0.
- Architecture **NgModule** classique : `AppModule` déclare les 16 composants, tous marqués
  `standalone: false`.
- `provideHttpClient(withInterceptorsFromDi())` + `HTTP_INTERCEPTORS` (`app.module.ts:57-62`).
- Aucune bibliothèque d'état, aucune bibliothèque UI hors Bootstrap 5.

Découpage des dossiers : un dossier plat par composant à la racine de `src/app/`, nommé en
kebab-case (`books-list`, `create-book`, `book-details`, `borrow-book`…). Services dans
`src/app/_service/`, modèles dans `src/app/_model/`, sécurité dans `src/app/_auth/`.

### Routing

`app-routing.module.ts` — 13 routes, toutes les routes métier protégées par `AuthGuard` avec
un tableau `data:{roles:[...]}`.

```ts
{path: 'books',       component: BooksListComponent,  canActivate:[AuthGuard], data:{roles:['Admin']}},
{path: 'borrow-book', component: BorrowBookComponent, canActivate:[AuthGuard], data:{roles:['User']}},
```

`AuthGuard.canActivate` (`_auth/auth.guard.ts:21`) vérifie la présence du jeton puis délègue
à `UsersService.roleMatch`, qui compare aux rôles stockés dans `localStorage`.

Navigation : `header.component.html`, un `<li class="nav-item">` par entrée, masqué par
`*ngIf="userService.roleMatch(['Admin'])"`.

**Aucune route de réservation** — `NON PRÉSENT DANS LE CODE ANALYSÉ`.

### Services

| Service | Fichier | URL de base |
|---|---|---|
| `BooksService` | `_service/books.service.ts` | `${environment.apiUrl}/admin/books` |
| `UsersService` | `_service/users.service.ts` | `${environment.apiUrl}/admin/users` |
| `BorrowService` | `_service/borrow.service.ts` | `${environment.apiUrl}/borrow` |
| `UserAuthService` | `_service/user-auth.service.ts` | — (`localStorage`) |

Le pattern est net et **directement reproductible** : `@Injectable({providedIn:'root'})`,
un `private baseURL` construit sur `environment.apiUrl`, une méthode par endpoint renvoyant
un `Observable<T>` typé, aucune gestion d'erreur dans le service.

`ReservationService` — `NON PRÉSENT DANS LE CODE ANALYSÉ`.

Aucun service n'utilise `HttpParams` : le filtre statut introduira ce mécanisme.

### Composants réutilisables

**Il n'y en a aucun.** Recherche menée sur tout `src/app/` :

| Motif cherché | Fichiers trouvés |
|---|---|
| `spinner`, `loading`, `isLoading` | **aucun** |
| `errorMessage` | **aucun** |
| `confirm(`, `alert(` | **aucun** |
| `modal` | **aucun** |
| `badge` | **aucun** |
| `<select` | **aucun** |
| `catchError`, `HttpErrorResponse` | `_auth/auth.interceptor.ts` seulement |

Il n'existe donc ni composant de tableau partagé, ni badge de statut, ni modale de
confirmation, ni système de notification. `books-list.component.html` et
`borrow-book.component.html` sont deux tableaux Bootstrap recopiés l'un sur l'autre.

Ce qui **est** réutilisable, ce sont des conventions, pas du code : structure de tableau
`table table-success table-striped`, boutons `btn btn-success` / `btn-danger`,
formulaire `container col-md-6`.

### Formulaires

**Template-driven**, systématiquement : `FormsModule` importé dans `AppModule`,
`[(ngModel)]` + `name` sur chaque champ (`create-book.component.html:7`), ou `#f="ngForm"` +
`(ngSubmit)` (`login.component.html:2`). `ReactiveFormsModule` n'est **importé nulle part**.

Aucun formulaire existant n'affiche d'erreur de validation, ni ne désactive son bouton de
soumission.

### Gestion des erreurs

Deux niveaux, tous deux insuffisants pour la Séance 3 :

1. **`AuthInterceptor`** (`_auth/auth.interceptor.ts:24-36`) : sur `401` ⇒ `router.navigate(['/login'])`,
   sur `403` ⇒ `router.navigate(['/forbidden'])`, puis `throwError(() => err)`.
   L'erreur est bien propagée, mais **la navigation a déjà eu lieu** : le composant qui
   voudrait afficher un message n'est plus à l'écran.
2. **Dans les composants** : `error => console.log(error)`, à l'identique dans
   `create-book.component.ts:26`, `login.component.ts:39`, `borrow-book.component.ts:46`.
   `books-list.component.ts:37` fait de même. **Aucun message n'atteint jamais l'utilisateur.**

État : `NON PRÉSENT DANS LE CODE ANALYSÉ` pour tout affichage d'erreur métier.

### Gestion du loading

`NON PRÉSENT DANS LE CODE ANALYSÉ`. Aucun composant n'expose de drapeau de chargement, aucun
template n'affiche d'indicateur. Les tableaux se peuplent d'un coup, sans transition.

### Styles / UI

- Bootstrap 5.3.8, importé globalement dans `src/styles.css`.
- Thème sombre imposé en dur sur `<body>` dans `index.html`
  (`background-color: #1a1a1b; color: white`). À prendre en compte : un `alert-danger`
  Bootstrap reste lisible, un texte gris clair ne le sera pas.
- Fichiers `.css` de composants **tous vides**.
- Libellés de l'interface existante en **anglais** (« Book List », « Borrow »), alors que les
  messages d'erreur du backend sont en **français**. Le nouvel écran sera en français, ce qui
  introduit une incohérence assumée — la consigne et les messages serveur sont en français.

### Dette à ne pas reproduire

`books-list.component.ts` contient une quinzaine de `console.log('DIAG …')`, ainsi que des
injections de `ChangeDetectorRef`, `ApplicationRef` et `NgZone` avec appels manuels à
`detectChanges()` et `appRef.tick()` (lignes 30-36) — vestiges d'une session de débogage.
**Ce n'est pas un pattern du projet, c'est un résidu.** Le nouvel écran n'a aucune raison de
forcer la détection de changements.

---

## 5. Matrice Backend / Frontend / Consigne

| Besoin Séance 3 | Backend existant | Frontend existant | Compatible ? | Action nécessaire |
|---|---|---|---|---|
| Récupérer les réservations | `GET /api/reservations` — CONFORME | aucun — NON PRÉSENT | ✅ | Créer `ReservationService.lister()` |
| Filtrer par statut | `?statut=` — CONFORME | aucun — NON PRÉSENT | ✅ | `HttpParams`, `<select>` dans le composant liste |
| Récupérer les livres | `GET /admin/books` — CONFORME (jeton simple) | `BooksService.getBooksList()` — CONFORME | ✅ | **Réutiliser tel quel**, rien à écrire |
| Récupérer les adhérents | `GET /admin/users` — CONFORME **rôle Admin** | `UsersService.getUsersList()` — CONFORME | ⚠️ | **Réutiliser**, mais l'écran doit être en route `Admin` |
| Créer une réservation | `POST /api/reservations` — CONFORME | aucun — NON PRÉSENT | ✅ | `ReservationService.creer()` |
| Annuler | `PATCH /{id}/annuler` — CONFORME, préflight OK | aucun — NON PRÉSENT | ✅ | `ReservationService.annuler()` |
| Statuts typés | énumération `ReservationStatut` — CONFORME | aucun — NON PRÉSENT | ✅ | Type union TS + libellés |
| Erreurs 400 | `{"message":"Le champ livreId est obligatoire.","status":"400"}` — CONFORME | aucun — NON PRÉSENT | ✅ | Extracteur + zone d'erreur formulaire |
| Erreurs 404 | `{"message":"Livre avec l'id 999999 introuvable.",...}` — CONFORME | aucun — NON PRÉSENT | ✅ | idem |
| Erreurs 409 | `{"message":"RG-01 : …","status":"409"}` — CONFORME | aucun — NON PRÉSENT | ✅ | idem — **poste à 8 points** |
| Erreurs 401 / 403 | enveloppe Spring **sans `message`** — PARTIELLEMENT CONFORME | intercepteur qui **redirige** — PARTIELLEMENT CONFORME | ⚠️ | Extracteur tolérant + repli explicite |
| Erreur réseau / serveur arrêté | n/a | aucun — NON PRÉSENT | ⚠️ | Traiter `status 0` **et** `502/503/504` non-JSON |
| Rafraîchissement sans reload | n/a | `deleteBook()` rappelle `getBooks()` — pattern présent | ✅ | Reprendre le principe dans le conteneur |
| Navigation | n/a | `header.component.html` + `AuthGuard` — CONFORME | ✅ | Ajouter une entrée et une route |
| Gestion du loading | n/a | NON PRÉSENT | ⚠️ | À écrire intégralement |
| Liste vide | n/a | NON PRÉSENT | ⚠️ | À écrire intégralement |
| Confirmation avant action | n/a | NON PRÉSENT | ⚠️ | À écrire (`window.confirm` acceptable, modale Bootstrap préférable) |

---

## 6. Écarts identifiés

### BLOQUANT

---

**BLOQUANT-1 — La liste déroulante des adhérents impose une route `Admin`**

- **Fichier** : `bibliotheque-backend/.../controller/AdminController.java:64-65`, et à créer
  dans `bibliotheque-frontend/src/app/app-routing.module.ts`.
- **Problème** : `GET /admin/users` est annoté `@PreAuthorize("hasRole('Admin')")`. Vérifié
  en exécution : un jeton de rôle `User` reçoit `403`. Aucun autre endpoint ne liste les
  utilisateurs — `NON PRÉSENT DANS LE CODE ANALYSÉ`.
- **Exigence concernée** : § 2 de la consigne, « listes déroulantes alimentées par les
  endpoints existants » (6 points).
- **Impact** : si l'écran est déclaré `data:{roles:['User']}` par symétrie avec
  `borrow-book`, la liste déroulante des adhérents reçoit `403`, et l'`AuthInterceptor`
  **redirige aussitôt vers `/forbidden`**. L'écran devient inatteignable pour sa cible.
- **Solution** : déclarer la route avec `data:{roles:['Admin']}` et se connecter en `admin`
  pour la démonstration. C'est cohérent avec la nature de l'écran — un écran de *gestion*,
  qui réserve au nom d'un adhérent quelconque. **Aucune modification backend.**

---

**BLOQUANT-2 — Tout le module frontend Réservation est absent**

- **Fichiers** : `src/app/_model/`, `src/app/_service/`, `src/app/`, `app.module.ts`,
  `app-routing.module.ts`, `header.component.html`.
- **Problème** : ni modèle, ni service, ni composant, ni route, ni entrée de navigation.
- **Exigence concernée** : la totalité des 38 points.
- **Impact** : sans cela, rien n'est démontrable.
- **Solution** : les étapes 1 à 8 du § 8.

---

**BLOQUANT-3 — Aucun socle d'états (chargement / vide / erreur) dans le projet**

- **Fichiers** : tout `src/app/` ; constaté par recherche exhaustive (§ 4).
- **Problème** : aucun composant existant n'expose de drapeau de chargement ni n'affiche
  d'erreur. Le pattern dominant est `error => console.log(error)`.
- **Exigence concernée** : « Quatre états correctement gérés » (6 points) et « Affichage
  lisible des erreurs métier » (8 points) — **14 des 38 points**.
- **Impact** : rien à copier, tout à concevoir. C'est le poste de travail le plus lourd.
- **Solution** : machine à états explicite dans le conteneur (étape 4) et utilitaire
  d'extraction de message (étape 3).

---

### IMPORTANT

---

**IMPORTANT-1 — L'intercepteur redirige sur 401/403 avant tout affichage**

- **Fichier** : `src/app/_auth/auth.interceptor.ts:26-31`.
- **Problème** : `if (err.status === 401) router.navigate(['/login'])` ;
  `else if (err.status === 403) router.navigate(['/forbidden'])`. L'erreur est bien
  repropagée, mais la navigation est déjà partie.
- **Exigence concernée** : « aucun échec silencieux », « aucun comportement où le bouton
  semble ne rien faire ».
- **Impact** : jeton expiré pendant la démonstration ⇒ l'écran saute sur `/login` sans un mot
  d'explication. L'effet est franchement mauvais devant le formateur.
- **Solution** : sur une route `Admin` (BLOQUANT-1), aucun `403` métier ne devrait survenir.
  Ne **pas** modifier l'intercepteur — il est partagé par tout le projet et le toucher
  dépasse le périmètre. Prévoir simplement une reconnexion fraîche avant la démonstration
  (validité du jeton : `app.jwt.validity-seconds=18000`, soit 5 h) et documenter le
  comportement dans la PR.

---

**IMPORTANT-2 — La panne serveur ne se présente pas pareil selon le mode de lancement**

- **Fichiers** : `bibliotheque-frontend/nginx.conf:30`, `src/environments/environment*.ts`.
- **Problème** : le test explicitement demandé par l'épreuve — « arrêter le backend puis
  recharger la page » — produit deux erreurs différentes :
  - `ng serve` ⇒ appel direct à `localhost:8080`, connexion refusée, `HttpErrorResponse.status === 0` ;
  - Docker ⇒ nginx relaie `/api/`, le conteneur `backend` est absent, nginx renvoie
    **`502 Bad Gateway` avec un corps HTML**.
- **Exigence concernée** : quatrième état, « erreur » (6 points), et le test que le formateur
  exécutera lui-même.
- **Impact** : un traitement qui ne couvre que `status === 0` laisse l'écran afficher un
  message inadapté — voire tenter de lire `err.error.message` sur du HTML — dans le mode que
  le formateur choisira peut-être.
- **Solution** : dans l'extracteur (étape 3), traiter `status === 0` **et**
  `status >= 500` **et** le cas où `err.error` n'est pas un objet JSON, avec un message
  d'inaccessibilité commun.

---

**IMPORTANT-3 — Le jeu de données ne permet pas de démontrer le quota RG-03**

- **Emplacement** : base PostgreSQL en service.
- **Problème** : relevé réel — 8 livres, dont **3 seulement** épuisés (`102 Les Soleils des
  independances`, `302 toto`, `103 armand`) et 5 en stock. RG-03 exige **4** réservations
  actives tentées sur **4 livres distincts** (RG-02 interdit de réserver deux fois le même).
  Il manque un quatrième livre réservable.
- **Exigence concernée** : scénario de démonstration n° 6 (erreur 409), 8 points d'erreurs.
- **Impact** : le 409 RG-03 est **impossible à provoquer** en l'état.
- **Solution** : avant la démonstration, créer un quatrième livre à `noOfCopies: 0` via
  `POST /admin/books`. Voir § 12, préparation.

---

**IMPORTANT-4 — Les réservations en base expirent pendant la journée de démonstration**

- **Emplacement** : base en service.
- **Problème** : les deux seules réservations (`id 3` et `id 4`, toutes deux `EN_ATTENTE`)
  portent `dateExpiration = 2026-08-28T11:04:20Z`. Le balayage
  `ReservationExpirationScheduler` passe toutes les 15 minutes et les basculera en `EXPIREE`.
- **Exigence concernée** : scénarios 2 (liste remplie), 9 (annulation réussie).
- **Impact** : passé 11:04 UTC, plus aucune réservation annulable ⇒ le bouton d'annulation
  disparaît de toutes les lignes, et le scénario 9 tombe à l'eau.
- **Solution** : recréer un jeu de réservations juste avant le passage. Voir § 12.

---

**IMPORTANT-5 — Aucun statut `DISPONIBLE`, `ANNULEE`, `EXPIREE` ou `HONOREE` en base**

- **Emplacement** : base en service — relevé : `Counter({'EN_ATTENTE': 2})`.
- **Problème** : le filtre par statut ne peut être démontré que sur `EN_ATTENTE`, et la règle
  « le bouton d'annulation n'apparaît pas pour les autres statuts » n'est pas observable.
- **Exigence concernée** : filtre (8 points), visibilité conditionnelle du bouton (5 points).
- **Impact** : deux exigences visibles resteraient invérifiables devant le formateur.
- **Solution** : préparer au moins une `ANNULEE` (une annulation suffit) et, si le temps le
  permet, une `DISPONIBLE` via le cycle emprunt/retour. Voir § 12.

---

**IMPORTANT-6 — `HONOREE` n'est jamais produit par le backend**

- **Fichier** : `service/ReservationService.java` — aucun `setStatut(HONOREE)`.
- **Problème** : le filtre `HONOREE`, exigé par la consigne, renverra toujours `[]`.
- **Impact** : aucun, si c'est assumé. Risque de passer pour un bug si ce n'est pas expliqué.
- **Solution** : conserver l'entrée de filtre — la consigne l'impose — et **s'en servir
  délibérément pour démontrer l'état « liste vide »**. Un écart transformé en atout.

---

### AMÉLIORATION

**AMÉLIORATION-1 — Filtrer la liste des adhérents sur le rôle `User`**
`GET /admin/users` renvoie aussi les administrateurs (`admin`, `ange`). Techniquement
réservables, mais sémantiquement discutables dans une liste « adhérent ». Un `.filter()`
client sur `role[].roleName === 'User'` produit une liste plus juste. À arbitrer : le filtre
masque des comptes réservables, ce qui pourrait surprendre. **Recommandation : afficher tout
le monde**, l'écran est un écran d'administration.

**AMÉLIORATION-2 — Modale Bootstrap plutôt que `window.confirm`**
La consigne exige « demander une confirmation », sans en imposer la forme. `window.confirm`
est natif, sans dépendance, et n'est pas un `alert()` (qui, lui, est interdit). Une modale
Bootstrap est plus soignée mais coûte un composant de plus. **Recommandation :
`window.confirm` d'abord ; modale seulement si le temps le permet.**

**AMÉLIORATION-3 — `GET /admin/users` expose les empreintes BCrypt**
`Users.password` n'est pas annoté `@JsonIgnore`. Défaut serveur réel, hors périmètre de la
Séance 3 et **à ne pas corriger dans cette branche**. À signaler dans la PR.

**AMÉLIORATION-4 — Nettoyer les traces `DIAG` de `books-list.component.ts`**
Hors périmètre. À ne pas mêler à cette branche, mais à mentionner en revue.

**AMÉLIORATION-5 — Tests unitaires du service et de l'extracteur d'erreur**
Le projet a des `.spec.ts` générés mais vides de contenu utile (`should be created`). Des
tests `HttpTestingController` sur `ReservationService` et des tests purs sur l'extracteur
seraient rapides à écrire et valoriseraient la PR. Non exigé par le barème.

---

## 7. Architecture cible proposée

Respecte les conventions relevées au § 4 : dossiers plats en kebab-case, services dans
`_service/`, modèles dans `_model/`, composants `standalone: false` déclarés dans `AppModule`,
formulaire template-driven.

```
src/app/
├── _model/
│   └── reservation.ts                          ← NOUVEAU
├── _service/
│   ├── reservation.service.ts                  ← NOUVEAU
│   ├── api-error.ts                            ← NOUVEAU (fonction pure)
│   ├── books.service.ts                        ← réutilisé tel quel
│   └── users.service.ts                        ← réutilisé tel quel
├── reservations/                               ← NOUVEAU — conteneur
│   ├── reservations.component.ts | .html | .css
├── reservations-list/                          ← NOUVEAU — présentation
│   ├── reservations-list.component.ts | .html | .css
├── create-reservation/                         ← NOUVEAU — formulaire
│   ├── create-reservation.component.ts | .html | .css
├── app.module.ts                               ← MODIFIÉ (3 déclarations)
├── app-routing.module.ts                       ← MODIFIÉ (1 route)
└── header/header.component.html                ← MODIFIÉ (1 lien)
```

Nommage : `create-reservation` suit `create-book`, `reservations-list` suit `books-list` /
`users-list`.

### Modèles / types — `_model/reservation.ts`

```ts
export type ReservationStatut =
  'EN_ATTENTE' | 'DISPONIBLE' | 'ANNULEE' | 'EXPIREE' | 'HONOREE';

export const STATUTS: ReservationStatut[] = [...];   // alimente le filtre
export const STATUTS_ANNULABLES: ReservationStatut[] = ['EN_ATTENTE', 'DISPONIBLE'];

export interface Reservation {          // miroir exact de ReservationResponse
  reservationId: number;
  livreId: number;
  livreNom: string;
  adherentId: number;
  adherentNom: string;
  dateReservation: string;              // ISO 8601, pas Date : c'est ce que le JSON contient
  dateExpiration: string;
  statut: ReservationStatut;
}

export interface ReservationRequest { livreId: number; adherentId: number; }
```

`STATUTS_ANNULABLES` est la **source unique** de la règle de visibilité du bouton : elle sera
lue par le template, jamais réécrite en dur.

Les modèles `Books` et `Users` existants sont réutilisés sans modification.

### Service API — `_service/reservation.service.ts`

Calqué sur `BooksService`. **Il ne gère aucune erreur** : il expose des `Observable` bruts,
la politique d'erreur appartient au conteneur — c'est le contrat déjà en vigueur dans le
projet.

```ts
@Injectable({providedIn: 'root'})
export class ReservationService {
  private baseURL = `${environment.apiUrl}/api/reservations`;
  constructor(private httpClient: HttpClient) {}

  lister(statut?: ReservationStatut): Observable<Reservation[]>   // HttpParams si statut défini
  creer(requete: ReservationRequest): Observable<Reservation>     // POST
  annuler(id: number): Observable<Reservation>                    // PATCH `${baseURL}/${id}/annuler`, corps {}
}
```

Point de vigilance : `HttpClient.patch()` exige un corps ; passer `{}`.

### Utilitaire d'erreur — `_service/api-error.ts`

Fonction pure, testable sans `TestBed`. **C'est la pièce qui porte les 8 points du barème.**

```ts
export function messageErreur(err: HttpErrorResponse): string
```

Ordre de résolution :

1. `err.status === 0` → « Le serveur est inaccessible. Vérifiez que le backend est démarré. »
2. `err.status >= 500` → même message d'inaccessibilité (couvre le 502 nginx, IMPORTANT-2)
3. `err.error` est un objet portant une chaîne `message` non vide → **retourner ce message**
   (couvre 400 / 404 / 409 : c'est le cas nominal de l'épreuve)
4. `err.status === 401` → « Session expirée, reconnectez-vous. »
5. `err.status === 403` → « Vous n'avez pas les droits nécessaires. »
6. défaut → « Erreur inattendue (HTTP ${err.status}). » — le code est cité, jamais un
   « Une erreur est survenue » nu

L'étape 3 passe **avant** 401/403 : si le serveur fournit un message, c'est lui qui gagne.

### Composant conteneur — `reservations/`

Route `/reservations`. Seul à injecter des services. Détient tout l'état :

```ts
reservations: Reservation[] = [];
livres: Books[] = [];
adherents: Users[] = [];
filtre: ReservationStatut | 'TOUS' = 'TOUS';
chargement = false;
erreurChargement: string | null = null;   // erreur d'écran (bandeau + Réessayer)
erreurCreation: string | null = null;     // erreur métier, à côté du formulaire
erreurAction: string | null = null;       // erreur d'annulation
annulationEnCours: number | null = null;  // id de la ligne en cours
```

Méthodes : `ngOnInit()` (charge livres + adhérents + réservations),
`charger()`, `onFiltreChange(statut)`, `onCreer(requete)`, `onAnnuler(reservation)`,
`reessayer()`.

**Distinction délibérée entre `erreurChargement` et `erreurCreation`** : la consigne exige
que l'erreur métier de création s'affiche *à côté du formulaire*, tandis que l'échec de
chargement remplace la liste. Les confondre coûterait des points sur deux critères.

Les listes livres et adhérents sont chargées **une fois** dans `ngOnInit` : elles ne changent
pas au fil de l'écran, et un échec sur elles ne doit pas condamner la liste des réservations.

### Composant liste — `reservations-list/`

Purement présentationnel, **aucun service injecté**.

```ts
@Input() reservations: Reservation[] = [];
@Input() chargement = false;
@Input() erreur: string | null = null;
@Input() filtre: ReservationStatut | 'TOUS' = 'TOUS';
@Input() annulationEnCours: number | null = null;
@Output() filtreChange = new EventEmitter<ReservationStatut | 'TOUS'>();
@Output() annuler = new EventEmitter<Reservation>();
@Output() reessayer = new EventEmitter<void>();

estAnnulable(r: Reservation): boolean   // STATUTS_ANNULABLES.includes(r.statut)
classeBadge(s: ReservationStatut): string
```

Le template rend **exactement un** des quatre états, dans cet ordre de priorité :
`chargement` → `erreur` → `reservations.length === 0` → tableau. La priorité importe : sans
elle, un échec de chargement afficherait « Aucune réservation », ce qui est faux et coûte le
critère « liste vide distincte de l'erreur ».

La confirmation (`window.confirm`) est déclenchée **ici**, avant d'émettre `annuler` : le
conteneur ne reçoit que des intentions confirmées.

### Composant formulaire — `create-reservation/`

**Aucun service injecté.**

```ts
@Input() livres: Books[] = [];
@Input() adherents: Users[] = [];
@Input() erreur: string | null = null;
@Input() envoiEnCours = false;
@Output() creer = new EventEmitter<ReservationRequest>();

livreId: number | null = null;
adherentId: number | null = null;
```

Deux `<select>` en `[(ngModel)]`. Bouton :

```html
[disabled]="!livreId || !adherentId || envoiEnCours"
```

Le message d'erreur est rendu juste sous le bouton, dans un `alert alert-danger`.

### Gestion des états

Un seul état actif à la fois dans la liste, arbitré par le conteneur et rendu par la liste.
Les erreurs de création et d'annulation vivent **hors** de cette machine : elles n'effacent
jamais le tableau.

### Gestion des erreurs

Toutes les branches `error:` des trois abonnements du conteneur appellent `messageErreur(err)`
et affectent le champ approprié. **Aucune ne se contente d'un `console.log`.**

---

## 8. Plan d'implémentation par étapes

### Étape 1 — Branche et point de départ

- **Objectif** : partir d'une base propre, correctement nommée.
- **Fichiers créés/modifiés** : aucun.
- **Logique** : `git checkout -b feature/reservation-ui-clement-kengne` depuis la branche
  courante `feature/reservation-clement-kengne` (le backend de la séance 2 y est nécessaire).
- **Dépendances** : aucune.
- **Risques** : partir de `main` ferait perdre le module Réservation backend.
- **Validation** : `git status` propre, `ng build` passe avant toute modification.

### Étape 2 — Modèle `_model/reservation.ts`

- **Objectif** : typer le domaine, aligné sur `ReservationResponse`.
- **Créés** : `src/app/_model/reservation.ts`.
- **Logique** : type union `ReservationStatut`, constantes `STATUTS` et
  `STATUTS_ANNULABLES`, interfaces `Reservation` et `ReservationRequest`.
- **Dépendances** : aucune.
- **Risques** : typer les dates en `Date` alors que le JSON porte des chaînes ⇒ `DatePipe`
  reçoit une chaîne quoi qu'il arrive ; typer en `string` est le reflet honnête du transport.
- **Validation** : `ng build` passe ; les champs correspondent un à un à la réponse relevée au § 3.

### Étape 3 — Utilitaire `_service/api-error.ts` — **priorité maximale**

- **Objectif** : la brique des 8 points d'erreurs métier.
- **Créés** : `src/app/_service/api-error.ts`.
- **Logique** : les six branches du § 7, dans l'ordre indiqué.
- **Dépendances** : `HttpErrorResponse`.
- **Risques** : `err.error` peut être une **chaîne HTML** (502 nginx) ou `null`. Tester le
  type avant d'accéder à `.message`, sinon exception silencieuse dans la branche d'erreur —
  exactement le « échec silencieux » que la consigne interdit.
- **Validation** : vérifier à la main les six formes d'entrée, dont
  `{status: 409, error: {message: 'RG-01 : …', status: '409'}}` → doit rendre le message RG-01
  **intact, accents compris**.

### Étape 4 — `_service/reservation.service.ts`

- **Objectif** : centraliser les trois appels.
- **Créés** : `src/app/_service/reservation.service.ts`.
- **Logique** : `lister(statut?)` avec `HttpParams` conditionnels, `creer()`, `annuler()`.
- **Dépendances** : étape 2, `environment`.
- **Risques** : oublier le corps `{}` du `PATCH` ; oublier que `apiUrl` vaut déjà `/api` en
  production, d'où `/api/api/reservations` — **c'est correct**, nginx retire le premier
  segment (§ 2).
- **Validation** : vérifier dans l'onglet Réseau que l'URL appelée est bien
  `http://localhost:8080/api/reservations` en `ng serve`.

### Étape 5 — Composant liste `reservations-list/`

- **Objectif** : les 8 points de liste et 6 points d'états, en affichage pur.
- **Créés** : les trois fichiers du composant.
- **Modifiés** : `app.module.ts` (déclaration).
- **Logique** : les 6 colonnes, `DatePipe` en `dd/MM/yyyy HH:mm`, badge de statut,
  `<select>` de filtre à 6 entrées, bouton d'annulation sous `*ngIf="estAnnulable(r)"`,
  et les quatre états dans l'ordre de priorité du § 7.
- **Dépendances** : étape 2.
- **Risques** : afficher « Aucune réservation » alors que le chargement a échoué —
  l'ordre `chargement → erreur → vide → données` l'empêche. Utiliser `*ngIf/else` ou des
  blocs mutuellement exclusifs, pas quatre `*ngIf` indépendants.
- **Validation** : forcer chacun des quatre états en affectant les `@Input` à la main, et
  vérifier qu'un seul bloc s'affiche à chaque fois.

### Étape 6 — Composant formulaire `create-reservation/`

- **Objectif** : les 6 points de formulaire.
- **Créés** : les trois fichiers.
- **Modifiés** : `app.module.ts`.
- **Logique** : deux `<select>` en `[(ngModel)]` avec `name`, `[disabled]` sur le bouton,
  zone `alert-danger` pour `@Input() erreur`.
- **Dépendances** : étape 2, `FormsModule` (déjà importé).
- **Risques** : `[(ngModel)]` sans attribut `name` dans un `<form>` lève une erreur Angular à
  l'exécution ; `<option [ngValue]="l.bookId">` et non `[value]`, sinon l'identifiant remonte
  en chaîne et le backend reçoit un type inattendu.
- **Validation** : bouton grisé tant qu'une des deux sélections manque ; les deux listes se
  peuplent depuis l'API.

### Étape 7 — Conteneur `reservations/`

- **Objectif** : orchestration, chargement, erreurs, rafraîchissement.
- **Créés** : les trois fichiers.
- **Modifiés** : `app.module.ts`.
- **Logique** : l'état et les méthodes du § 7 ; `onCreer` ⇒ succès : effacer l'erreur,
  réinitialiser le formulaire, **rappeler `charger()`** (pas de reload) ; échec : affecter
  `erreurCreation`. `onAnnuler` ⇒ succès : `charger()` ; échec : `erreurAction`.
- **Dépendances** : étapes 3, 4, 5, 6 ; `BooksService` et `UsersService` existants.
- **Risques** : ne pas remettre `chargement = false` dans la branche d'erreur ⇒ l'écran reste
  bloqué sur le spinner, **le défaut que l'épreuve teste explicitement**. Mettre l'affectation
  dans les deux branches (ou en `finalize`).
- **Validation** : les dix scénarios du § 12 passent.

### Étape 8 — Route et navigation

- **Objectif** : rendre l'écran atteignable.
- **Modifiés** : `app-routing.module.ts`, `header/header.component.html`.
- **Logique** :
  ```ts
  {path: 'reservations', component: ReservationsComponent,
   canActivate: [AuthGuard], data: {roles: ['Admin']}}
  ```
  et un `<li class="nav-item">` avec `routerLink="/reservations"`,
  `*ngIf="userService.roleMatch(['Admin'])"`.
- **Dépendances** : étape 7.
- **Risques** : déclarer `roles:['User']` ⇒ BLOQUANT-1.
- **Validation** : lien visible sous `admin`, masqué sous `lecteur` ; accès direct à
  `/reservations` sans jeton ⇒ redirection `/login`.

### Étape 9 — Préparation des données de démonstration

- **Objectif** : rendre les dix scénarios provocables.
- **Fichiers** : aucun (données uniquement).
- **Logique** : voir § 12.
- **Risques** : IMPORTANT-3 et IMPORTANT-4.
- **Validation** : chacun des dix scénarios rejoué au moins une fois avant le passage.

### Étape 10 — Captures, PR, relecture

Voir § 14.

---

## 9. Gestion détaillée des états

| État | Condition | Rendu | Piège |
|---|---|---|---|
| **Chargement** | `chargement === true` | Spinner Bootstrap + « Chargement des réservations… », à la place du tableau | Doit repasser à `false` **dans la branche d'erreur aussi**. Doit réapparaître au changement de filtre, pas seulement au premier affichage. |
| **Données** | `!chargement && !erreur && reservations.length > 0` | Le tableau | — |
| **Liste vide** | `!chargement && !erreur && reservations.length === 0` | `alert alert-info` : **« Aucune réservation »** | Ne doit **jamais** s'afficher en même temps qu'une erreur. |
| **Erreur** | `!chargement && erreur !== null` | `alert alert-danger` avec le message + bouton **« Réessayer »** | Le bouton rappelle `charger()`, jamais `location.reload()`. Le tableau est masqué. |

Le formulaire de création reste visible dans les quatre états : il n'est pas tributaire du
chargement de la liste, et le masquer priverait de tout recours en cas d'erreur.

---

## 10. Gestion détaillée des erreurs métier

| Cas | Détection | Message affiché | Emplacement |
|---|---|---|---|
| **400** champ manquant | `status === 400`, `error.message` présent | message serveur, ex. « Le champ livreId est obligatoire. » | sous le formulaire |
| **404** livre inexistant | `status === 404` | « Livre avec l'id 999999 introuvable. » | sous le formulaire |
| **404** adhérent inexistant | `status === 404` | « Utilisateur avec l'id 999999 introuvable. » | sous le formulaire |
| **409 création** (RG-01/02/03) | `status === 409` | message serveur **intégral**, la référence de règle comprise | sous le formulaire |
| **409 annulation** (RG-06) | `status === 409` | « RG-06 : une réservation ANNULEE ne plus changer d'état. » (texte serveur) | bandeau au-dessus de la liste |
| **404 annulation** | `status === 404` | « Réservation avec l'id … introuvable. » | bandeau au-dessus de la liste |
| **Réseau** (`ng serve`) | `status === 0` | « Le serveur est inaccessible. Vérifiez que le backend est démarré. » + Réessayer | à la place de la liste |
| **502/503/504** (Docker) | `status >= 500` | même message | à la place de la liste |
| **401** | `status === 401`, pas de `error.message` | « Session expirée, reconnectez-vous. » — l'intercepteur aura déjà redirigé (IMPORTANT-1) | — |
| **403** | `status === 403` | « Vous n'avez pas les droits nécessaires. » | — |
| **Inattendu** | tout le reste | « Erreur inattendue (HTTP `status`). » — le code figure toujours | selon l'origine |

Règle d'or : **si le serveur fournit un `message`, c'est ce message qui s'affiche**, jamais
une reformulation. Le barème récompense l'affichage du message serveur, et les messages RG-01
à RG-06 sont déjà rédigés pour l'utilisateur final.

Les trois champs d'erreur (`erreurChargement`, `erreurCreation`, `erreurAction`) sont remis à
`null` au début de l'opération correspondante, afin qu'un message périmé ne survive pas à une
tentative réussie.

---

## 11. Scénarios de test manuels

Prérequis : `docker compose up -d`, connexion en `admin` / `admin123`, écran `/reservations`.

**Liste et filtre**
- [ ] T01 — L'écran s'ouvre, le tableau montre les réservations, 6 colonnes remplies.
- [ ] T02 — Les dates sont lisibles (`28/08/2026 11:04`), pas la chaîne ISO.
- [ ] T03 — Le filtre propose exactement 6 entrées.
- [ ] T04 — Filtre `EN_ATTENTE` ⇒ seules les `EN_ATTENTE` restent ; onglet Réseau : `?statut=EN_ATTENTE`.
- [ ] T05 — Filtre `Tous` ⇒ aucun paramètre `statut` dans l'URL.
- [ ] T06 — Filtre `HONOREE` ⇒ « Aucune réservation ».

**États**
- [ ] T07 — Spinner visible au chargement initial (ralentir le réseau si besoin).
- [ ] T08 — Spinner visible à chaque changement de filtre.
- [ ] T09 — `docker compose stop backend`, recharger ⇒ message d'inaccessibilité, **pas** de spinner figé.
- [ ] T10 — Bouton « Réessayer » présent ; `docker compose start backend`, cliquer ⇒ la liste revient, sans F5.

**Formulaire**
- [ ] T11 — Les deux listes déroulantes sont peuplées depuis l'API.
- [ ] T12 — Bouton grisé au départ, grisé avec un seul champ, actif avec les deux.
- [ ] T13 — Création valide ⇒ 201, liste rafraîchie, nouvelle ligne visible, aucun rechargement.
- [ ] T14 — Le formulaire se réinitialise après succès.

**Erreurs**
- [ ] T15 — Réserver un livre en stock (`L2`) ⇒ message RG-01 complet sous le formulaire.
- [ ] T16 — Rejouer la même réservation ⇒ message RG-02.
- [ ] T17 — Quatrième réservation active du même adhérent ⇒ message RG-03.
- [ ] T18 — 404 livre : supprimer un livre entre le chargement de la liste déroulante et l'envoi.
- [ ] T19 — Aucun `alert()` : `grep -rn "alert(" src/app/` ne remonte que des classes CSS.
- [ ] T20 — Aucun message générique quand le serveur en fournit un.

**Annulation**
- [ ] T21 — Bouton présent sur `EN_ATTENTE` et `DISPONIBLE`, **absent** sur `ANNULEE` / `EXPIREE`.
- [ ] T22 — Clic ⇒ confirmation demandée ; refuser ⇒ aucun appel réseau.
- [ ] T23 — Confirmer ⇒ `PATCH /api/reservations/{id}/annuler` dans l'onglet Réseau.
- [ ] T24 — Statut passé à `ANNULEE`, bouton disparu, sans rechargement.
- [ ] T25 — Annuler une réservation déjà annulée (deux onglets) ⇒ message RG-06.

**Architecture**
- [ ] T26 — `grep -rn "HttpClient" src/app/reservations* src/app/create-reservation` ⇒ aucun résultat.
- [ ] T27 — `ng build` sans erreur ni avertissement nouveau.

---

## 12. Scénarios de démonstration — déroulé des 8 minutes

### Préparation (avant le passage, hors chronomètre)

```bash
export API=http://localhost:8090
T=$(curl -s -X POST $API/authenticate -H 'Content-Type: application/json' \
    -d '{"username":"admin","password":"admin123"}' \
    | python3 -c 'import sys,json;print(json.load(sys.stdin)["jwtToken"])')

# IMPORTANT-3 : un 4e livre epuise, sans quoi RG-03 est indemontrable.
curl -s -X POST $API/admin/books -H "Authorization: Bearer $T" \
  -H 'Content-Type: application/json' \
  -d '{"bookName":"DEMO - Le Docker Illustre","bookAuthor":"Demo","bookGenre":"Demo","noOfCopies":0}'

# IMPORTANT-4 : jeu de reservations frais (les deux en base expirent le 28/08 a 11:04 UTC).
# 3 reservations actives pour l'adherent 151 (A1) -> la 4e declenchera RG-03 en direct.
# IMPORTANT-5 : en annuler une pour disposer d'un statut ANNULEE.
```

Vérifications finales :

- [ ] `docker compose ps` ⇒ les quatre services `healthy`.
- [ ] Au moins un livre `noOfCopies > 0` (RG-01) — `L1..L5` conviennent.
- [ ] Quatre livres `noOfCopies = 0` (RG-03).
- [ ] Trois réservations actives sur le même adhérent.
- [ ] Une réservation `ANNULEE`.
- [ ] Connexion `admin` fraîche (jeton valable 5 h).
- [ ] Onglet Réseau des outils de développement déjà ouvert.
- [ ] Un second onglet prêt pour le scénario 10.

### Déroulé

| Temps | Scénario | Geste | Point du barème |
|---:|---|---|---|
| 0:00–0:40 | **1. Chargement** | Ouvrir `/reservations` depuis le lien de navigation, montrer le spinner | états (6) |
| 0:40–1:20 | **2. Liste remplie** | Parcourir les 6 colonnes, montrer les badges de statut | liste (8) |
| 1:20–2:00 | Filtre | `EN_ATTENTE`, puis `Tous` ; montrer le `?statut=` dans l'onglet Réseau | liste (8) |
| 2:00–2:30 | **3. Liste vide** | Filtre `HONOREE` ⇒ « Aucune réservation » | états (6) |
| 2:30–3:30 | **4. Erreur serveur** | `docker compose stop backend`, F5 ⇒ message d'inaccessibilité ; `start backend`, **Réessayer** | états (6) |
| 3:30–4:15 | **5. Création réussie** | Montrer le bouton grisé, sélectionner livre + adhérent, valider ⇒ la ligne apparaît sans reload | formulaire (6) |
| 4:15–5:15 | **6. Erreur 409** | RG-01 sur `L2` ; puis RG-02 en rejouant ; puis RG-03 sur la 4e | **erreurs (8)** |
| 5:15–5:45 | **7. Erreur 400** | Via curl préparé, ou en montrant le bouton désactivé qui l'empêche côté UI | **erreurs (8)** |
| 5:45–6:15 | **8. Erreur 404** | Réserver un livre supprimé entre-temps | **erreurs (8)** |
| 6:15–7:00 | **9. Annulation** | Confirmation, `PATCH` dans l'onglet Réseau, statut `ANNULEE`, bouton disparu | annulation (5) |
| 7:00–7:30 | **10. 409 annulation** | Depuis le second onglet, annuler la même réservation ⇒ message RG-06 | annulation (5) |
| 7:30–8:00 | **Architecture** | Montrer `reservation.service.ts` et les trois composants ; souligner l'absence de `HttpClient` dans les composants | architecture (5) |

Le budget est serré : les scénarios 6 à 8, qui pèsent 8 points, occupent volontairement la
tranche la plus large.

---

## 13. Vérification du barème

| Critère | Points | État actuel | Risque | Travail nécessaire |
|---|---:|---|---|---|
| Liste + colonnes + filtre | 8 | Backend `CONFORME` (`livreNom` et `adherentNom` déjà servis) ; frontend `NON PRÉSENT` | **Faible** — les données arrivent prêtes à l'emploi | Étapes 2, 4, 5 |
| Quatre états | 6 | `NON PRÉSENT`, et **aucun pattern à copier** dans le projet | **Élevé** — piège du spinner figé, et confusion vide/erreur | Étapes 5, 7 + T07-T10 |
| Formulaire + listes API | 6 | Endpoints `CONFORME` ; frontend `NON PRÉSENT` | **Moyen** — dépend de la route `Admin` (BLOQUANT-1) | Étapes 6, 8 |
| **Erreurs 409/400/404** | **8** | Backend `CONFORME` : enveloppe `{message, status}` uniforme, messages métier prêts | **Moyen** — tout le risque est dans l'extracteur et dans les 401/403/502 hors format | **Étape 3, prioritaire** |
| Annulation + confirmation | 5 | Backend `CONFORME`, préflight `PATCH` vérifié | **Faible** techniquement ; **moyen** côté données (IMPORTANT-5) | Étapes 5, 7, 9 |
| Architecture | 5 | Pattern de service `CONFORME` et reproductible ; découpage `NON PRÉSENT` | **Faible** | Étapes 4 à 7 |

Le backend rapporte gratuitement une large part des 8 points d'erreurs : les messages RG-01 à
RG-06 sont déjà rédigés en français, lisibles, et transportés dans un champ unique. **Le seul
vrai risque sur ce poste est un extracteur qui échouerait sur une réponse non-JSON** — d'où
la priorité donnée à l'étape 3.

Le poste le plus fragile n'est pas celui qu'on croit : ce sont les **6 points d'états**, parce
qu'ils sont les seuls sans aucun appui dans le code existant et que l'épreuve les teste
activement (arrêt du backend).

---

## 14. Git / Pull Request

### Branche

```
feature/reservation-ui-clement-kengne
```

Créée depuis `feature/reservation-clement-kengne`, qui porte le backend de la séance
précédente. Le format demandé par la consigne est `feature/reservation-ui-prenom-nom`.

### Étapes de commit

1. `feat(front): modele et types des reservations`
2. `feat(front): extraction du message d'erreur de l'API`
3. `feat(front): service API des reservations`
4. `feat(front): composant liste avec filtre et quatre etats`
5. `feat(front): formulaire de creation avec listes deroulantes`
6. `feat(front): conteneur de l'ecran de gestion des reservations`
7. `feat(front): route /reservations et entree de navigation`
8. `docs: captures et notes de recette`

### Contenu attendu de la PR

- Objet : écran de gestion des réservations, Séance 3.
- Endpoints consommés, avec leurs codes réels.
- Justification de la route `Admin` (BLOQUANT-1) — c'est le choix le plus susceptible d'être
  questionné en revue.
- Tableau des six erreurs métier, avec le message serveur affiché pour chacune.
- Mention des deux formes de panne serveur traitées (`status 0` et `502`).
- Mention des défauts **constatés mais volontairement non corrigés** (empreintes BCrypt
  exposées par `GET /admin/users`, traces `DIAG` de `books-list`), pour montrer qu'ils sont
  vus sans élargir le périmètre.

### Captures obligatoires

- [ ] 1. état de chargement (spinner visible)
- [ ] 2. liste remplie (6 colonnes, badges)
- [ ] 3. liste vide (« Aucune réservation »)
- [ ] 4. refus 409 affiché (message RG-01 sous le formulaire)

À déposer dans `screenshots/`, aux côtés des captures existantes.

### Relecture par un pair

- [ ] Relecteur désigné.
- [ ] Points à faire vérifier en priorité : absence de `HttpClient` dans les composants,
      ordre de priorité des quatre états, comportement à backend arrêté.
- [ ] Commentaires traités avant fusion.

---

## 15. Risques et points d'attention

| # | Risque | Probabilité | Impact | Parade |
|---:|---|---|---|---|
| 1 | Spinner figé quand l'appel échoue | **Élevée** | Perte directe sur les 6 points d'états — c'est le test explicite de l'épreuve | `chargement = false` dans les deux branches, ou `finalize()` ; scénario T09 rejoué |
| 2 | `err.error` non-JSON (502 nginx) fait planter l'extracteur | **Élevée** | Échec silencieux, interdit par la consigne | Vérifier le type avant d'accéder à `.message` (étape 3) |
| 3 | Route déclarée `roles:['User']` | Moyenne | Liste déroulante des adhérents morte, écran inutilisable | BLOQUANT-1 ; T11 |
| 4 | Confusion « liste vide » / « erreur » | Moyenne | Perte sur deux critères | Ordre de priorité strict des quatre blocs |
| 5 | Impossible de provoquer RG-03 en démonstration | **Élevée si non préparé** | Perte sur les 8 points d'erreurs | IMPORTANT-3 : créer un 4ᵉ livre épuisé |
| 6 | Réservations expirées avant le passage | Moyenne | Plus rien à annuler, scénario 9 perdu | IMPORTANT-4 : jeu recréé juste avant |
| 7 | Jeton expiré pendant la démonstration | Faible (5 h de validité) | Redirection brutale sur `/login` | Reconnexion fraîche avant le passage |
| 8 | `<option [value]>` au lieu de `[ngValue]` | Moyenne | Identifiant envoyé en chaîne | Étape 6 ; vérifier le corps dans l'onglet Réseau |
| 9 | Tentation de corriger les défauts hors périmètre | Moyenne | PR illisible, revue diluée | Les lister dans la PR, ne pas les traiter |
| 10 | Reprise des `console.log('DIAG')` par mimétisme | Faible | Qualité perçue | Ne pas s'inspirer de `books-list.component.ts` |

---

## 16. Ordre exact recommandé pour l'implémentation

Après validation de ce plan :

1. **Étape 1** — créer la branche `feature/reservation-ui-clement-kengne`.
2. **Étape 2** — `_model/reservation.ts`.
3. **Étape 3** — `_service/api-error.ts`. *Volontairement avant le service : c'est la pièce à
   8 points, elle mérite d'être écrite l'esprit frais et non expédiée en fin de parcours.*
4. **Étape 4** — `_service/reservation.service.ts`.
5. **Étape 5** — `reservations-list/` (liste, filtre, quatre états, bouton conditionnel).
6. **Étape 6** — `create-reservation/` (deux `<select>`, validation, zone d'erreur).
7. **Étape 7** — `reservations/` (conteneur : état, chargement, erreurs, rafraîchissement).
8. **Étape 8** — route + entrée de navigation.
9. **Étape 9** — préparation du jeu de données de démonstration.
10. **Étape 10** — recette T01→T27, captures, PR, relecture.

Les étapes 5 et 6 sont indépendantes l'une de l'autre et peuvent être inversées. Toutes les
autres sont séquentielles.

---

## 17. Checklist finale avant livraison

**Code**
- [ ] `ng build` passe sans erreur.
- [ ] `grep -rn "HttpClient\|fetch(\|axios" src/app/reservations src/app/reservations-list src/app/create-reservation` ⇒ vide.
- [ ] `grep -rn "alert(" src/app/` ⇒ aucun appel (les classes `alert-*` de Bootstrap ne comptent pas).
- [ ] Aucun `console.log` résiduel dans le code livré.
- [ ] Aucune dépendance npm ajoutée (`git diff package.json` vide).
- [ ] Aucun fichier backend modifié (`git diff --stat bibliotheque-backend/` vide).

**Fonctionnel**
- [ ] Les 27 tests manuels du § 11 sont passés.
- [ ] Les 10 scénarios de démonstration ont été rejoués au moins une fois de bout en bout.

**Barème**
- [ ] Liste : 6 colonnes + filtre à 6 entrées.
- [ ] États : les quatre, mutuellement exclusifs, spinner jamais figé.
- [ ] Formulaire : deux listes déroulantes API, bouton conditionnel.
- [ ] Erreurs : les six situations affichent le message du serveur.
- [ ] Annulation : conditionnelle, confirmée, mise à jour sans reload, 409 affiché.
- [ ] Architecture : un service, trois composants, `@Input`/`@Output`.

**Livrable**
- [ ] Branche `feature/reservation-ui-clement-kengne` poussée.
- [ ] PR ouverte et décrite.
- [ ] Les 4 captures obligatoires figurent dans la description.
- [ ] Relecture par un pair effectuée, commentaires traités.
