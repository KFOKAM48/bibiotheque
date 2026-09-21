<h1 align="center">
    <br>
    Bibliothèque
    <br>
</h1>

[![Spring Boot](https://img.shields.io/badge/Spring-6DB33F?style=for-the-badge&logo=spring&logoColor=white)]()
[![Angular](https://img.shields.io/badge/Angular-DD0031?style=for-the-badge&logo=angular&logoColor=white)]()
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-336791?style=for-the-badge&logo=postgresql&logoColor=white)]()
[![Hibernate](https://img.shields.io/badge/Hibernate-59666C?style=for-the-badge&logo=Hibernate&logoColor=white)]()
[![Maven](https://img.shields.io/badge/apache_maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)]()
[![Bootstrap](https://img.shields.io/badge/Bootstrap-563D7C?style=for-the-badge&logo=bootstrap&logoColor=white)]()

Application full-stack de gestion de bibliothèque : **Spring Boot** (API REST) +
**Angular** (interface) + **MySQL** (persistance).

* Deux profils : **Admin** (CRUD livres et utilisateurs) et **User** (emprunter / rendre).
* Authentification par **JWT**.
* Mots de passe chiffrés avec **BCrypt**.
* Redirection vers une page *forbidden* si le rôle n'a pas accès à l'URL.

---

## Démarrage rapide (3 commandes)

```bash
git clone https://github.com/KFOKAM48/bibiotheque.git && cd bibiotheque
docker compose up --build
# puis ouvrez http://localhost:4200 — connexion : admin / admin123
```

La base PostgreSQL, le backend (8080) et le frontend (4200) démarrent ensemble.
Le compte administrateur et trois livres de démonstration sont créés
automatiquement au premier démarrage (service `db-init`).

---

## Sommaire

1. [Prérequis](#1-prérequis)
2. [État du dépôt : ce qui marche, ce qui ne marche pas](#2-état-du-dépôt--ce-qui-marche-ce-qui-ne-marche-pas)
3. [Arborescence](#3-arborescence)
4. [Démarrer le projet](#4-démarrer-le-projet)
5. [Créer le premier compte](#5-créer-le-premier-compte)
6. [Le trajet d'une donnée : du clic à la base](#6-le-trajet-dune-donnée--du-clic-à-la-base)
7. [Les API](#7-les-api)
8. [Rappel Git](#8-rappel-git)
9. [Captures d'écran](#9-captures-décran)

---

## 1. Prérequis

À installer **avant** la séance. Ne venez pas avec une machine vierge.

| Outil | Version | Vérifier avec |
|---|---|---|
| JDK | 17 ou + | `java -version` |
| Node.js | 20 ou + | `node -v` |
| npm | fourni avec Node | `npm -v` |
| Docker Desktop | à jour, **démarré** | `docker -v` puis `docker compose version` |
| Git | quelconque | `git --version` |
| IDE | IntelliJ IDEA / VS Code | — |

Si l'une de ces commandes ne répond pas, l'outil n'est pas dans votre `PATH` :
c'est à régler avant 8h30, pas pendant l'exercice.

---

## 2. État du dépôt : ce qui marche, ce qui ne marche pas

Ce dépôt est un projet **réel et daté**. Il ne se lance pas tout seul sur une
machine d'aujourd'hui. C'est volontaire : savoir démarrer un projet inconnu,
c'est d'abord savoir diagnostiquer pourquoi il refuse de démarrer.

### Ce qui est déjà là

* Un backend Spring Boot complet : entités, repositories, contrôleurs, sécurité JWT.
* Un frontend Angular complet : 15 composants, routage, guard, intercepteur HTTP.
* Des fichiers Docker : `Dockerfile` backend et frontend, `docker-compose.yml` (db + backend + frontend + `db-init`).

### Ce qui marche, ce qui coince encore

| Constat | Détail |
|---|---|
| **JDK moderne** | `pom.xml` cible Spring Boot 2.4.5 et Java 1.8 ; le Lombok 1.18.16 d'origine ne compilait pas sur JDK 17+. Résolu en **modernisant** : Lombok monté à **1.18.30** (compatible JDK 17/21) et image Docker construite avec un **JDK 17** (voir `bibliotheque-backend/Dockerfile`). |
| **Le frontend est en Angular 14** | Node officiellement supporté : 16. L'image le construit avec `node:16` ; en local, `npm start` passe sous Node 20/22 avec un avertissement *Unsupported*. |
| **Base de données** | **PostgreSQL 16** dans Docker (service `db`). Le schéma et les tables sont créés par Hibernate (`ddl-auto=update`), le compte admin et trois livres par le service `db-init`. |
| **Swagger** | Ajouté via springdoc : http://localhost:8080/swagger-ui.html, avec bouton *Authorize* pour le JWT. |
| **L'URL de l'API est en dur** | `http://localhost:8080` est écrit dans les trois services Angular, pas dans `environment.ts`. C'est volontaire : ce code s'exécute dans le navigateur, et le port 8080 est publié sur l'hôte par Docker. |

---

## 3. Arborescence

```
bibliothèque/
├── bibliotheque-backend/           API REST Spring Boot — port 8080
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
│       │   │   ├── JwtRequest.java     corps du POST /authenticate
│       │   │   ├── JwtResponse.java    réponse : utilisateur + token
│       │   │   └── JsonDataSerializer.java  formate les dates en dd-MM-yyyy
│       │   ├── dao/                accès base — Spring Data JPA
│       │   │   ├── BooksRepository.java
│       │   │   ├── UsersRepository.java     findByUsername
│       │   │   └── BorrowRepository.java    findByUserId, findByBookId
│       │   ├── controller/         les points d'entrée HTTP
│       │   │   ├── BooksController.java     /admin/books
│       │   │   ├── AdminController.java     /admin/users
│       │   │   ├── BorrowController.java    /borrow
│       │   │   └── JwtController.java       /authenticate
│       │   ├── service/
│       │   │   └── JwtService.java     vérifie le couple login / mot de passe
│       │   ├── configuration/
│       │   │   ├── WebSecurityConfiguration.java     qui a le droit d'aller où
│       │   │   ├── JwtRequestFilter.java             lit le header Authorization
│       │   │   ├── JwtAuthenticationEntryPoint.java  renvoie 401
│       │   │   └── CorsConfiguration.java            autorise le front
│       │   ├── util/JwtUtil.java       fabrique et valide les tokens
│       │   └── exceptions/NotFoundException.java     -> HTTP 404
│       ├── main/resources/application.properties     port, URL base, identifiants
│       └── test/java/...           un seul test : le contexte démarre-t-il ?
│
├── bibliotheque-frontend/          interface Angular — port 4200
│   ├── package.json                dépendances npm + scripts
│   ├── angular.json                configuration de build
│   └── src/
│       ├── index.html              la seule vraie page HTML
│       ├── main.ts                 démarre AppModule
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
│           └── <15 composants>/    un dossier par écran (html / css / ts / spec)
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

## 4. Démarrer le projet

### 4.1 Tout d'un coup (recommandé) : Docker

```bash
docker compose up --build
```

Les services démarrent dans l'ordre :

| Service | Rôle | Port | Prêt quand… |
|---|---|---|---|
| `db` | PostgreSQL 16, schéma `bibliotheque` | 5432 | `pg_isready` répond (healthcheck) |
| `backend` | API Spring Boot | 8080 | le healthcheck de `db` est vert |
| `db-init` | insère admin + livres de démo | — | les tables Hibernate existent |
| `frontend` | interface Angular (nginx) | 4200 | le backend est démarré |

L'application est utilisable sur **http://localhost:4200** (admin / admin123).

### 4.2 À la main (repli)

**Base** — un PostgreSQL 16 doit écouter sur `localhost:5432` avec le schéma
`bibliotheque`. Les identifiants attendus sont dans
[`application.properties`](bibliotheque-backend/src/main/resources/application.properties)
(`postgres` / `postgres`), ou surchargez-les par variables d'environnement
(`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).

**Backend** :

```bash
cd bibliotheque-backend
./mvnw spring-boot:run          # Windows : mvnw.cmd spring-boot:run
```

> Le projet a été modernisé pour compiler sur JDK 17+ (Lombok 1.18.30).
> Si vous voyez encore `NoSuchFieldError ... JCTree$JCImport`, votre cache
> Maven garde l'ancienne version : supprimez `~/.m2/repository/org/projectlombok`
> puis relancez. Voir la [section 2](#2-état-du-dépôt--ce-qui-marche-ce-qui-ne-marche-pas).

**Frontend** :

```bash
cd bibliotheque-frontend
npm install
npm start                       # équivaut à : ng serve
```

L'interface est sur **http://localhost:4200**, l'API sur **http://localhost:8080**.

### 4.3 Vérifier que la base est bien là

```bash
docker compose exec db psql -U postgres -d bibliotheque -c '\dt'
```

Au démarrage, `spring.jpa.hibernate.ddl-auto=update` a créé les tables
manquantes ; `db-init` a ajouté les rôles, le compte admin et trois livres.

---

## 5. Créer le premier compte

Avec Docker, **rien à faire** : le service `db-init` insère automatiquement le
compte administrateur (connexion : **admin / admin123**) et trois livres au
premier démarrage. Le script (`db-init/init.sh`) est idempotent et attend que
les tables aient été créées par Hibernate avant d'insérer.

En mode manuel, le premier administrateur s'insère en SQL, **après** le premier
démarrage du backend. Le mot de passe doit être un hachage **BCrypt**
(`WebSecurityConfiguration` déclare un `BCryptPasswordEncoder`) ; le hachage
ci-dessous correspond à `admin123` :

```bash
docker compose exec db psql -U postgres -d bibliotheque

-- 1. Regardez d'abord ce qu'Hibernate a réellement créé (camelCase -> snake_case).
\dt
\d users
\d role

-- 2. Puis insérez, en adaptant aux colonnes affichées.
INSERT INTO role (role_name) VALUES ('Admin'), ('User');

INSERT INTO users (user_id, username, name, password)
VALUES (1, 'admin', 'Administrateur',
        '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696');

INSERT INTO user_role (user_id, role_id)
VALUES (1, (SELECT role_id FROM role WHERE role_name = 'Admin'));

-- 3. Avancez la séquence Hibernate au-delà des ID posés à la main.
SELECT setval('hibernate_sequence', 100, true);
```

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
| 3 | Navigateur | [`books.service.ts`](bibliotheque-frontend/src/app/_service/books.service.ts) | Traduit l'appel en `POST http://localhost:8080/admin/books`, objet sérialisé en JSON. |
| 4 | Navigateur | [`auth.interceptor.ts`](bibliotheque-frontend/src/app/_auth/auth.interceptor.ts) | **Toute** requête sortante passe ici : il ajoute l'en-tête `Authorization: Bearer <token>`. C'est lui aussi qui redirige vers `/login` sur un 401 et vers `/forbidden` sur un 403. |
| 5 | Réseau | — | La requête quitte le navigateur. Ouvrez l'onglet *Réseau* des DevTools : vous devez voir le POST, son corps et son en-tête. |
| 6 | Backend | [`CorsConfiguration.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/CorsConfiguration.java) | Le port 4200 n'est pas le port 8080 : sans cette autorisation CORS, le navigateur refuserait la réponse. |
| 7 | Backend | [`JwtRequestFilter.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/JwtRequestFilter.java) | Extrait le token du header, en tire le `username`, recharge l'utilisateur et le pose dans le `SecurityContext`. Filtre exécuté **avant** tout contrôleur. |
| 8 | Backend | [`WebSecurityConfiguration.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java) | Décide si la requête a le droit de continuer. Sans authentification valide → 401 émis par `JwtAuthenticationEntryPoint`. |
| 9 | Backend | [`BooksController.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/controller/BooksController.java) | `@PostMapping("/books")` reçoit le JSON, `@RequestBody` le transforme en objet `Books`. `@PreAuthorize("hasRole('Admin')")` refuse si le rôle ne colle pas → 403. |
| 10 | Backend | [`BooksRepository.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/dao/BooksRepository.java) | `save(book)`. L'interface est vide : Spring Data en génère l'implémentation au démarrage. |
| 11 | Backend | [`Books.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java) | `@Entity` / `@Table(name = "Books")` : c'est cette classe qui dit à Hibernate quelle table et quelles colonnes viser. |
| 12 | Base | PostgreSQL | Hibernate émet l'`INSERT`. `spring.jpa.show-sql=true` l'affiche dans la console : lisez-le, c'est la preuve que le trajet est complet. |
| 13 | Retour | — | L'objet sauvegardé (avec son `bookId`) repart en JSON, le `subscribe()` de l'étape 2 se déclenche et route vers `/books`. |

Le même trajet vaut pour la lecture, la modification et la suppression : seuls
le verbe HTTP et la méthode du repository changent.

**Exercice de lecture** : refaites ce tableau, seul, pour l'emprunt d'un livre
(`borrow-book` → `BorrowController`). Vous y trouverez une différence notable :
le contrôleur y modifie **deux** tables.

---

## 7. Les API

Base : `http://localhost:8080`

> **Documentation interactive (Swagger)** : http://localhost:8080/swagger-ui.html
> — toutes les routes, testables dans le navigateur. Cliquez sur *Authorize* et
> collez le `jwtToken` obtenu via `/authenticate`.

### Authentification

`POST /authenticate` — accessible sans token, renvoie l'utilisateur et son JWT.

```json
{ "username": "admin", "password": "admin123" }
```

### Livres — `/admin/books`

| Verbe | URL | Rôle | Description |
|---|---|---|---|
| GET | `/admin/books` | — | Liste tous les livres |
| GET | `/admin/books/{id}` | Admin | Un livre par son id |
| POST | `/admin/books` | Admin | Crée un livre |
| PUT | `/admin/books/{id}` | Admin | Modifie un livre |
| DELETE | `/admin/books/{id}` | Admin | Supprime un livre |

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
| POST | `/admin/users` | authentifié | Crée un utilisateur (le mot de passe est chiffré ici) |
| PUT | `/admin/users/{id}` | Admin | Modifie un utilisateur |

```json
{
    "username": "marie",
    "name": "Marie Dupont",
    "password": "motdepasse",
    "role": [ { "roleName": "User" } ]
}
```

### Emprunts — `/borrow`

| Verbe | URL | Description |
|---|---|---|
| GET | `/borrow` | Tous les emprunts |
| GET | `/borrow/user/{id}` | Les emprunts d'un utilisateur |
| GET | `/borrow/book/{id}` | L'historique d'un livre |
| POST | `/borrow` | Emprunter : décrémente `noOfCopies`, échéance à 7 jours |
| PUT | `/borrow` | Rendre : incrémente `noOfCopies`, pose la date de retour |

```json
{ "bookId": 3, "userId": 5 }
```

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
