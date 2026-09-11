<h1 align="center">
    <br>
    Bibliothèque
    <br>
</h1>

[![Spring Boot](https://img.shields.io/badge/Spring-6DB33F?style=for-the-badge&logo=spring&logoColor=white)]()
[![Angular](https://img.shields.io/badge/Angular-DD0031?style=for-the-badge&logo=angular&logoColor=white)]()
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)]()
[![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)]()
[![Hibernate](https://img.shields.io/badge/Hibernate-59666C?style=for-the-badge&logo=Hibernate&logoColor=white)]()
[![Maven](https://img.shields.io/badge/apache_maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)]()
[![Bootstrap](https://img.shields.io/badge/Bootstrap-563D7C?style=for-the-badge&logo=bootstrap&logoColor=white)]()

Application full-stack de gestion de bibliothèque : **Spring Boot** (API REST) +
**Angular** (interface) + **PostgreSQL** (persistance), le tout orchestré par
**Docker Compose**.

* Deux profils : **Admin** (CRUD livres et utilisateurs) et **User** (emprunter / rendre).
* Authentification par **JWT**.
* Mots de passe chiffrés avec **BCrypt**.
* Redirection vers une page *forbidden* si le rôle n'a pas accès à l'URL.

---

## Sommaire

1. [Prérequis](#1-prérequis)
2. [Démarrage rapide](#2-démarrage-rapide)
3. [Arborescence](#3-arborescence)
4. [Démarrer sans Docker](#4-démarrer-sans-docker)
5. [Les comptes](#5-les-comptes)
6. [Le trajet d'une donnée : du clic à la base](#6-le-trajet-dune-donnée--du-clic-à-la-base)
7. [Les API](#7-les-api)
8. [Rappel Git](#8-rappel-git)
9. [Captures d'écran](#9-captures-décran)

---

## 1. Prérequis

### Avec Docker — la voie recommandée

| Outil | Version | Vérifier avec |
|---|---|---|
| Docker Desktop / Engine | à jour, **démarré** | `docker compose version` puis `docker ps` |
| Git | quelconque | `git --version` |

C'est tout. Ni JDK, ni Node : les images de build les embarquent.

### Sans Docker — si vous lancez chaque brique à la main

| Outil | Version | Vérifier avec |
|---|---|---|
| JDK | **21** ou + | `java -version` |
| Node.js | **22.22+ ou 24.15+** | `node -v` |
| PostgreSQL | 16 ou + | `psql --version` |
| IDE | IntelliJ IDEA / VS Code | — |

Si l'une de ces commandes ne répond pas, l'outil n'est pas dans votre `PATH`.

---

## 2. Démarrage rapide

Trois commandes, du clone à l'application ouverte :

```bash
git clone <url-du-depot> bibliotheque && cd bibliotheque
cp .env.example .env          # facultatif : les valeurs par défaut suffisent
docker compose up --build
```

Puis **<http://localhost:4200>**, connexion `admin` / `admin123`.

| Service | Rôle | Port sur votre poste |
|---|---|---|
| `db` | PostgreSQL 17, schéma `bibliotheque` | 5432 |
| `backend` | API Spring Boot | 8080 |
| `frontend` | interface Angular servie par nginx | 4200 |

Quelques points qui méritent d'être lus avant de modifier quoi que ce soit :

* **Le backend attend que la base soit réellement prête.** `depends_on` seul
  n'attend que le démarrage du conteneur ; c'est le `healthcheck` `pg_isready`
  du service `db`, combiné à `condition: service_healthy`, qui attend la
  disponibilité du serveur.
* **Le frontend n'appelle jamais `http://localhost:8080`.** Ce code s'exécute
  dans votre navigateur, où `localhost` désigne votre machine et non le réseau
  Docker. Il appelle `/api`, sur la même origine que la page, et c'est nginx —
  lui bien à l'intérieur du réseau Docker — qui relaie vers `backend:8080`.
  Voir [`nginx.conf`](bibliotheque-frontend/nginx.conf).
* **Aucun mot de passe dans les `Dockerfile`.** Tout passe par variables
  d'environnement, alimentées par `.env` (non versionné).
* **Les données survivent** à `docker compose down` grâce au volume nommé
  `db-data`. Pour repartir d'une base vide : `docker compose down -v`.
* **Un port déjà pris ?** Posez `FRONTEND_PORT`, `BACKEND_PORT` ou `DB_PORT`
  dans `.env` — les ports internes aux conteneurs, eux, ne changent pas.

### Commandes utiles

```bash
docker compose ps                      # état des trois services
docker compose logs -f backend         # suivre les logs de l'API
docker compose exec db psql -U bibliotheque -d bibliotheque   # ouvrir la base
docker compose build --no-cache        # reconstruire de zéro
docker compose down -v                 # tout arrêter et vider la base
```

---

## 3. Arborescence

```
bibliothèque/
├── docker-compose.yml              les trois services : db, backend, frontend
├── .env.example                    identifiants et ports — à copier en .env
│
├── bibliotheque-backend/           API REST Spring Boot — port 8080
│   ├── Dockerfile                  build Maven/JDK 21, puis image JRE seule
│   ├── pom.xml                     dépendances Maven + version de Java
│   ├── mvnw, mvnw.cmd              wrapper Maven (pas besoin d'installer Maven)
│   └── src/
│       ├── main/java/com/ibizabroker/bibliotheque/
│       │   ├── BibliothequeApplication.java   point d'entrée (main)
│       │   ├── entity/             les objets métier == les tables
│       │   │   ├── Books.java          un livre (+ borrowBook / returnBook)
│       │   │   ├── Users.java          un utilisateur, lié à des Role
│       │   │   ├── Role.java           "Admin" ou "User"
│       │   │   ├── Borrow.java         un emprunt (dates emprunt / retour)
│       │   │   ├── Reservation.java    une réservation, liée à un livre et un adhérent
│       │   │   └── ReservationStatut.java  EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE
│       │   ├── dto/                ce qui entre et sort de l'API
│       │   │   ├── JwtRequest / JwtResponse        corps et réponse du POST /authenticate
│       │   │   ├── UserResponse / RoleResponse     un compte publié SANS son mot de passe
│       │   │   ├── UserCreateRequest / UserUpdateRequest / PasswordChangeRequest
│       │   │   ├── BookRequest                     titre, auteur, exemplaires — validés
│       │   │   ├── BorrowRequest / ReturnRequest / BorrowResponse
│       │   │   └── ReservationRequest / ReservationResponse
│       │   ├── dao/                accès base — Spring Data JPA
│       │   │   ├── BooksRepository.java
│       │   │   ├── UsersRepository.java     findByUsername
│       │   │   ├── RoleRepository.java      findByRoleName
│       │   │   ├── BorrowRepository.java    findByUserId, findByBookId
│       │   │   └── ReservationRepository.java  file d'attente, quota, échéances
│       │   ├── controller/         les points d'entrée HTTP, fins : ils valident et délèguent
│       │   │   ├── BooksController.java        /admin/books
│       │   │   ├── AdminController.java        /admin/users, /admin/roles
│       │   │   ├── MeController.java           /me
│       │   │   ├── BorrowController.java       /borrow
│       │   │   ├── ReservationController.java  /api/reservations
│       │   │   └── JwtController.java          /authenticate
│       │   ├── service/            toutes les règles métier, et les transactions
│       │   │   ├── JwtService.java          vérifie le couple login / mot de passe
│       │   │   ├── UserService.java         comptes, rôles, mots de passe
│       │   │   ├── BookService.java         catalogue et conditions de retrait
│       │   │   ├── BorrowService.java       emprunt, retour, RG-07
│       │   │   └── ReservationService.java  RG-01 à RG-07, cycle de vie du statut
│       │   ├── configuration/
│       │   │   ├── WebSecurityConfiguration.java     qui a le droit d'aller où
│       │   │   ├── JwtRequestFilter.java             lit le header Authorization
│       │   │   ├── JwtAuthenticationEntryPoint.java  renvoie 401
│       │   │   ├── AppelantCourant.java              « n'agir que sur ses propres données »
│       │   │   ├── CorsConfiguration.java            origines et méthodes autorisées
│       │   │   ├── OpenApiConfiguration.java         Swagger UI + bouton Authorize
│       │   │   ├── ReservationExpirationScheduler.java  balayage RG-04
│       │   │   └── DataSeeder.java     compte admin + livres au 1er démarrage
│       │   ├── util/JwtUtil.java       fabrique et valide les tokens
│       │   └── exceptions/         NotFoundException (404), BusinessRuleException (409),
│       │                           GlobalExceptionHandler (forme commune des erreurs)
│       ├── main/resources/application.properties     port, URL base, identifiants
│       ├── main/resources/db/migration/              schéma et données, versionnés par Flyway
│       └── test/                   suite d'API et de service, sur H2 (aucune base requise)
│
├── bibliotheque-frontend/          interface Angular — port 4200
│   ├── Dockerfile                  build Node 24, puis nginx servant le statique
│   ├── nginx.conf                  sert la SPA + relaie /api vers le backend
│   ├── package.json                dépendances npm + scripts
│   ├── angular.json                configuration de build
│   └── src/
│       ├── index.html              la seule vraie page HTML
│       ├── main.ts                 démarre AppModule
│       ├── environments/           apiUrl : http://localhost:8080 en dev, /api en prod
│       └── app/
│           ├── app.module.ts       déclare composants, services, intercepteur
│           ├── app-routing.module.ts   URL -> composant, + rôles autorisés
│           ├── _model/             les types TypeScript (books, users, borrow)
│           ├── _service/           les appels HTTP vers le backend
│           │   ├── books.service.ts      CRUD livres
│           │   ├── users.service.ts      CRUD utilisateurs + login
│           │   ├── borrow.service.ts     emprunts
│           │   └── user-auth.service.ts  token + rôles dans localStorage
│           ├── _auth/
│           │   ├── auth.guard.ts         bloque une route selon le rôle
│           │   └── auth.interceptor.ts   ajoute "Bearer <token>" partout
│           └── <16 composants>/    un dossier par écran (html / css / ts / spec)
│
├── screenshots/                    captures utilisées plus bas
├── SEANCE-1.md                     déroulé de la séance
└── EPREUVE-SEANCE-1.md             l'épreuve à rendre
```

**La règle à retenir** : côté backend, un dossier = une responsabilité
(`controller` reçoit, `service` décide, `dao` persiste, `entity` représente).
Côté frontend, un dossier = un écran, et tout ce qui parle au réseau vit dans
`_service`.

---

## 4. Démarrer sans Docker

Utile pour développer : on veut le rechargement à chaud de `ng serve`, et
attacher un débogueur au backend. Il faut alors les trois briques à la main.

### 4.1 La base de données

Le backend crée les tables, pas la base. Il faut donc la créer une fois :

```bash
createdb -U postgres bibliotheque
psql -U postgres -c "CREATE USER bibliotheque WITH PASSWORD 'bibliotheque';"
psql -U postgres -c "GRANT ALL PRIVILEGES ON DATABASE bibliotheque TO bibliotheque;"
psql -U postgres -d bibliotheque -c "GRANT ALL ON SCHEMA public TO bibliotheque;"
```

Ces valeurs sont celles par défaut de
[`application.properties`](bibliotheque-backend/src/main/resources/application.properties).
Chacune se surcharge sans toucher au fichier :

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/bibliotheque
export SPRING_DATASOURCE_USERNAME=bibliotheque
export SPRING_DATASOURCE_PASSWORD=bibliotheque
```

### 4.2 Le backend

```bash
cd bibliotheque-backend
./mvnw spring-boot:run          # Windows : mvnw.cmd spring-boot:run
```

Au démarrage, `spring.jpa.hibernate.ddl-auto=update` demande à Hibernate de
créer les tables manquantes. Vérifiez-le tout de suite :

```bash
psql -U bibliotheque -d bibliotheque -c '\dt' -c '\d books'
```

Pour obtenir aussi le compte administrateur et quelques livres :

```bash
APP_SEED_ENABLED=true ./mvnw spring-boot:run
```

L'API écoute sur **http://localhost:8080**.

### 4.3 Le frontend

```bash
cd bibliotheque-frontend
npm install
npm start                       # équivaut à : ng serve
```

L'interface est sur **http://localhost:4200**. En développement,
`environment.ts` pointe sur `http://localhost:8080` : le navigateur parle
directement au backend, et c'est
[`CorsConfiguration.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/CorsConfiguration.java)
qui autorise l'échange entre deux ports différents. En production (image
Docker), `environment.prod.ts` pointe sur `/api` et le problème de CORS
disparaît : tout est sur la même origine.

---

## 5. Les comptes

Avec `docker compose up`, la base n'est plus vide :
[`DataSeeder.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/DataSeeder.java)
crée au premier démarrage les deux rôles, deux comptes et quatre livres.

| Identifiant | Mot de passe | Rôle | Ce qu'il peut faire |
|---|---|---|---|
| `admin` | `admin123` | Admin | CRUD livres et utilisateurs |
| `lecteur` | `lecteur123` | User | emprunter et rendre |

Le seeder est **idempotent** (il ne recrée rien qui existe déjà) et **désactivé
par défaut** : `app.seed.enabled=false`. C'est `docker-compose.yml` qui pose
`APP_SEED_ENABLED=true`. Les identifiants du compte admin se changent dans
`.env` (`SEED_ADMIN_USERNAME`, `SEED_ADMIN_PASSWORD`).

### À la main, si vous partez d'une base vide sans seeder

`POST /admin/users` exige déjà un token : le premier administrateur s'insère
donc en SQL, **après** le premier démarrage du backend — sinon les tables
n'existent pas encore. Le mot de passe doit être un hachage **BCrypt** :
`WebSecurityConfiguration` déclare un `BCryptPasswordEncoder`, il n'acceptera
jamais un mot de passe en clair. Le hachage ci-dessous correspond à `admin123`.

```sql
-- 1. Regardez d'abord ce qu'Hibernate a réellement créé.
--    Les noms suivent la convention Spring Boot (camelCase -> snake_case),
--    mais vérifiez-les, ne les supposez pas.
\dt
\d users
\d role

-- 2. Puis insérez, en adaptant aux colonnes que \d vous a montrées.
INSERT INTO role (role_name) VALUES ('Admin'), ('User');

INSERT INTO users (user_id, username, name, password)
VALUES (1, 'admin', 'Administrateur',
        '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696');

INSERT INTO user_role (user_id, role_id)
VALUES (1, (SELECT role_id FROM role WHERE role_name = 'Admin'));

-- 3. Avancez la séquence d'Hibernate au-delà des identifiants posés à la main,
--    sinon la prochaine création depuis l'application entrera en collision.
--    (Sous PostgreSQL, GenerationType.AUTO crée une séquence par entité.)
ALTER SEQUENCE users_seq RESTART WITH 100;
```

Connexion : **admin / admin123**.

Vérification en ligne de commande, sans passer par le navigateur :

```bash
curl -X POST http://localhost:8080/authenticate \
     -H "Content-Type: application/json" \
     -d '{"username":"admin","password":"admin123"}'
```

Vous devez recevoir un JSON contenant `jwtToken`. Gardez-le : il sert pour tous
les autres appels.

```bash
curl http://localhost:8080/admin/users -H "Authorization: Bearer <le_token>"
```

---

## 6. Le trajet d'une donnée : du clic à la base

C'est l'objectif de la séance. Prenons **la création d'un livre** et suivons-la
couche par couche. Ouvrez les fichiers au fur et à mesure : ne lisez pas ce
tableau passivement.

| # | Où | Fichier | Ce qui se passe |
|---|---|---|---|
| 1 | Navigateur | [`create-book.component.html`](bibliotheque-frontend/src/app/create-book/create-book.component.html) | Vous remplissez le formulaire. `[(ngModel)]` recopie chaque champ dans l'objet `book` au fil de la frappe. |
| 2 | Navigateur | [`create-book.component.ts`](bibliotheque-frontend/src/app/create-book/create-book.component.ts) | Le clic déclenche `onSubmit()` → `saveBook()` → `booksService.createBook(this.book)`. |
| 3 | Navigateur | [`books.service.ts`](bibliotheque-frontend/src/app/_service/books.service.ts) | Traduit l'appel en `POST {apiUrl}/admin/books`, objet sérialisé en JSON. `apiUrl` vient de `environment.ts` : `http://localhost:8080` en développement, `/api` dans l'image Docker. |
| 4 | Navigateur | [`auth.interceptor.ts`](bibliotheque-frontend/src/app/_auth/auth.interceptor.ts) | **Toute** requête sortante passe ici : il ajoute l'en-tête `Authorization: Bearer <token>`. C'est lui aussi qui redirige vers `/login` sur un 401 et vers `/forbidden` sur un 403. |
| 5 | Réseau | — | La requête quitte le navigateur. Ouvrez l'onglet *Réseau* des DevTools : vous devez voir le POST, son corps et son en-tête. |
| 6 | Backend | [`CorsConfiguration.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/CorsConfiguration.java) | **En développement seulement** : le port 4200 n'est pas le port 8080, sans cette autorisation CORS le navigateur refuserait la réponse. Sous Docker la requête passe par nginx, donc même origine, donc aucun CORS en jeu. |
| 7 | Backend | [`JwtRequestFilter.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/JwtRequestFilter.java) | Extrait le token du header, en tire le `username`, recharge l'utilisateur et le pose dans le `SecurityContext`. Filtre exécuté **avant** tout contrôleur. |
| 8 | Backend | [`WebSecurityConfiguration.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java) | Décide si la requête a le droit de continuer. Sans authentification valide → 401 émis par `JwtAuthenticationEntryPoint`. |
| 9 | Backend | [`BooksController.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/controller/BooksController.java) | `@PostMapping("/books")` reçoit le JSON, `@RequestBody` le transforme en objet `Books`. `@PreAuthorize("hasRole('Admin')")` refuse si le rôle ne colle pas → 403. |
| 10 | Backend | [`BooksRepository.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/dao/BooksRepository.java) | `save(book)`. L'interface est vide : Spring Data en génère l'implémentation au démarrage. |
| 11 | Backend | [`Books.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java) | `@Entity` / `@Table(name = "Books")` : c'est cette classe qui dit à Hibernate quelle table et quelles colonnes viser. |
| 12 | Base | PostgreSQL | Hibernate émet l'`INSERT`. `spring.jpa.show-sql=true` l'affiche dans la console (`docker compose logs -f backend`) : lisez-le, c'est la preuve que le trajet est complet. |
| 13 | Retour | — | L'objet sauvegardé (avec son `bookId`) repart en JSON, le `subscribe()` de l'étape 2 se déclenche et route vers `/books`. |

Le même trajet vaut pour la lecture, la modification et la suppression : seuls
le verbe HTTP et la méthode du repository changent.

**Exercice de lecture** : refaites ce tableau, seul, pour l'emprunt d'un livre
(`borrow-book` → `BorrowController`). Vous y trouverez une différence notable :
le contrôleur y modifie **deux** tables.

---

## 7. Les API

Base : `http://localhost:8080` depuis votre poste (le port publié par le service
`backend`), ou `http://localhost:4200/api` en passant par nginx — c'est le
chemin qu'emprunte réellement l'interface.

Toutes les erreurs de l'API sortent avec la même forme, quel que soit l'endroit
où elles naissent : `{"status": "409", "message": "…"}`.

### Authentification

`POST /authenticate` — seule route accessible sans token. Renvoie le compte
(sans son mot de passe) et son JWT.

```json
{ "username": "admin", "password": "admin123" }
```

Identifiants refusés : `401` portant `{"status":"401","message":"INVALID_CREDENTIALS"}`.
Le même libellé sert pour un mot de passe faux et pour un compte inexistant :
distinguer les deux dirait à un attaquant quels identifiants existent.

`GET /me` — le compte du porteur du token, avec ses rôles. Aucun rôle
particulier n'est exigé. C'est par là qu'un client retrouve son `userId` après
un rechargement de page.

### Livres — `/admin/books`

| Verbe | URL | Rôle | Description |
|---|---|---|---|
| GET | `/admin/books` | authentifié | Liste tous les livres |
| GET | `/admin/books/{id}` | authentifié | Un livre par son id |
| POST | `/admin/books` | Admin | Crée un livre — `201` |
| PUT | `/admin/books/{id}` | Admin | Modifie un livre |
| DELETE | `/admin/books/{id}` | Admin | Supprime un livre |

`bookName`, `bookAuthor` et `noOfCopies` sont obligatoires ; `bookGenre` est
facultatif. Un nombre d'exemplaires négatif est refusé en `400` : RG-01 juge un
livre réservable à `noOfCopies <= 0`, un stock négatif y passerait pour une
indisponibilité.

La suppression répond `409` tant qu'une réservation est active ou qu'un
exemplaire est sorti. L'historique clos, lui, part avec le livre.

```json
{
    "bookName": "Le Petit Prince",
    "bookAuthor": "Antoine de Saint-Exupéry",
    "bookGenre": "Conte",
    "noOfCopies": 5
}
```

### Utilisateurs — `/admin/users`

| Verbe | URL | Rôle | Description |
|---|---|---|---|
| GET | `/admin/users` | Admin | Liste les utilisateurs |
| GET | `/admin/users/{id}` | Admin | Un utilisateur par son id |
| POST | `/admin/users` | Admin | Crée un utilisateur — `201` |
| PUT | `/admin/users/{id}` | Admin | Modifie nom, identifiant et rôles |
| PUT | `/admin/users/{id}/password` | Admin, ou l'intéressé | Change le mot de passe — `204` |
| DELETE | `/admin/users/{id}` | Admin | Supprime un compte — `204` |
| GET | `/admin/roles` | authentifié | Liste les rôles existants |

```json
{
    "username": "marie",
    "name": "Marie Dupont",
    "password": "motdepasse",
    "role": [ { "roleName": "User" } ]
}
```

Les quatre champs sont obligatoires. Le mot de passe est chiffré en BCrypt avant
insertion et **n'apparaît dans aucune réponse** ; le rôle cité doit déjà exister,
sans quoi la requête est refusée en `400` — cette route n'a pas à laisser un
client inventer ses propres habilitations.

Changer un mot de passe :

```json
{ "motDePasseActuel": "ancien", "nouveauMotDePasse": "nouveau" }
```

`motDePasseActuel` est exigé quand on change le sien — un token volé ne doit pas
suffire à verrouiller le compte de son propriétaire — et ignoré quand un
administrateur agit sur le compte d'un tiers.

La suppression répond `409` tant que le compte détient un livre ou porte une
réservation active, et lorsqu'un administrateur tente de se supprimer lui-même.

### Emprunts — `/borrow`

| Verbe | URL | Description |
|---|---|---|
| GET | `/borrow` | Tous les emprunts — **Admin** |
| GET | `/borrow/user/{id}` | Les emprunts d'un utilisateur — le sien, ou n'importe lequel pour un Admin |
| GET | `/borrow/book/{id}` | L'historique d'un livre — **Admin** |
| POST | `/borrow` | Emprunter : décrémente `noOfCopies`, échéance à 7 jours — `201` |
| PUT | `/borrow` | Rendre : incrémente `noOfCopies`, pose la date de retour |

```json
{ "bookId": 3, "userId": 5 }
```

La réponse porte aussi `bookName`, `userName` et `enRetard`, pour éviter au
client une requête par ligne affichée.

Rendre deux fois le même emprunt est refusé en `409` : le stock était sinon
incrémenté une seconde fois, et le catalogue finissait par annoncer plus
d'exemplaires que la bibliothèque n'en possède.

### Réservations — `/api/reservations`

| Verbe | URL | Description |
|---|---|---|
| GET | `/api/reservations` | Liste, filtrable par `?statut=` et `?adherentId=` |
| GET | `/api/reservations/{id}` | Une réservation |
| POST | `/api/reservations` | Réserver — `201`, corps `{ "livreId": 3, "adherentId": 5 }` |
| PATCH | `/api/reservations/{id}/annuler` | Annuler |
| DELETE | `/api/reservations/{id}` | Supprimer — `204` |

Les règles de gestion, toutes refusées en `409` :

| Règle | Énoncé |
|---|---|
| RG-01 | On ne réserve qu'un livre indisponible |
| RG-02 | Une seule réservation active par adhérent et par livre |
| RG-03 | Trois réservations actives simultanées au maximum |
| RG-04 | Validité de sept jours ; au-delà, la réservation passe `EXPIREE` |
| RG-05 | On n'annule qu'une réservation `EN_ATTENTE` ou `DISPONIBLE` |
| RG-06 | Une réservation `ANNULEE`, `EXPIREE` ou `HONOREE` ne change plus d'état |
| RG-07 | Un exemplaire promis à un réservataire n'est pas empruntable par un tiers |

Cycle de vie complet : la réservation naît `EN_ATTENTE` ; le retour d'un
exemplaire fait passer le premier de la file en `DISPONIBLE` ; l'emprunt par ce
réservataire la solde en `HONOREE`, ce qui libère sa place du quota RG-03.

### Habilitations

`/borrow/**` et `/api/reservations/**` appliquent la même règle : un adhérent
n'agit et ne consulte que ses propres enregistrements, un administrateur ceux de
tout le monde. Une requête sans token répond `401`, un accès interdit `403`.

---

## 8. Rappel Git

Le cycle complet, dans l'ordre, à savoir refaire sans regarder :

```bash
# 1. Partir d'une base à jour
git checkout main
git pull

# 2. Une branche par sujet. Nommez-la pour qu'on devine son contenu.
git switch -c feat/nom-du-sujet

# 3. Travailler, puis regarder ce qu'on s'apprête à livrer
git status
git diff

# 4. Choisir ce qui entre dans le commit — pas de "git add ." aveugle
git add <fichiers>
git commit -m "feat: message à l'impératif, une ligne, ce qui change et pourquoi"

# 5. Publier la branche
git push -u origin feat/nom-du-sujet

# 6. Ouvrir la Pull Request sur GitHub, et y décrire :
#    ce que ça fait, comment le tester, ce qui reste à faire.
```

Quelques réflexes :

* `git log --oneline --graph --all` pour voir où vous en êtes.
* Un commit = un changement cohérent. Dix fichiers sans rapport dans un commit,
  c'est une revue impossible.
* On ne pousse jamais sur `main` directement.
* `node_modules/`, `target/` et `dist/` ne sont **jamais** commités : c'est le
  rôle des `.gitignore` du dépôt. Si `git status` vous les propose, quelque
  chose ne va pas.

---

## 9. Captures d'écran

### Accueil et connexion

![Page d'accueil](./screenshots/home.png "Page d'accueil")
![Page de connexion](./screenshots/login.png "Page de connexion")

### Côté administrateur

| Écran | Aperçu |
|---|---|
| Liste des livres | ![Liste des livres](./screenshots/book_list.png) |
| Ajout d'un livre | ![Ajout d'un livre](./screenshots/book_add.png) |
| Modification | ![Modification](./screenshots/book_update.png) |
| Historique d'un livre | ![Détail livre](./screenshots/book_details.png) |
| Liste des utilisateurs | ![Liste des utilisateurs](./screenshots/user_list.png) |
| Ajout d'un utilisateur | ![Ajout utilisateur](./screenshots/user_add.png) |
| Emprunts d'un utilisateur | ![Détail utilisateur](./screenshots/user_details.png) |

### Côté utilisateur

| Écran | Aperçu |
|---|---|
| Emprunter | ![Emprunter](./screenshots/borrow_book.png) |
| Rendre | ![Rendre](./screenshots/return_book.png) |
| Accès refusé | ![Forbidden](./screenshots/forbidden.png) |
