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

* Deux profils : **Admin** (CRUD livres et utilisateurs, plus la circulation au
  guichet : il enregistre emprunts et retours au nom d'un adhérent) et **User**
  (emprunter / rendre pour lui-même).
* Authentification par **JWT**.
* Mots de passe chiffrés avec **BCrypt**.
* Redirection vers une page *forbidden* si le rôle n'a pas accès à l'URL.

---

## Sommaire

1. [Prérequis](#1-prérequis)
2. [État du dépôt : ce qui marche, ce qui ne marche pas](#2-état-du-dépôt--ce-qui-marche-ce-qui-ne-marche-pas)
3. [Arborescence](#3-arborescence)
4. [Démarrer le projet](#4-démarrer-le-projet)
5. [Créer le premier compte](#5-créer-le-premier-compte)
   * [5.1 Automatiquement — le service `seed`](#51-automatiquement--le-service-seed)
   * [5.2 À la main](#52-à-la-main--comprendre-ce-que-fait-le-seed)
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
* Aucune donnée : la base est vide au premier démarrage.

### Ce qui manque ou coince — c'est votre travail

Certains de ces points ont été traités en séance ; d'autres restent ouverts.

**Traités**

| Point | Ce qui a été fait |
|---|---|
| **Le backend ne compilait pas sur un JDK 17+** | `pom.xml` est passé à Spring Boot 2.7.18 et `java.version=17`. Boot 2.7 embarque Lombok 1.18.30, qui sait lire l'AST des JDK récents. Avant : `NoSuchFieldError ... JCTree$JCImport` sur JDK 17+. |
| **Aucun fichier Docker** | `docker-compose.yml` à la racine (base, backend, frontend) et un `Dockerfile` dans chaque sous-projet. Voir la [section 4](#4-démarrer-le-projet). |
| **Le frontend ne tournait pas sur Node 20+** | Angular 14 refuse Node 20 et au-delà. Le `Dockerfile` du frontend compile sur Node 16 : la version de Node de votre machine n'entre plus en jeu. |
| **La base devait exister à la main** | `POSTGRES_DB: bibliotheque` dans le compose : la base est créée au premier démarrage du conteneur. |

**Toujours ouverts — ce sont les exercices**

| Constat | Détail |
|---|---|
| **Aucun compte de départ par l'API** | `POST /admin/users` exige un utilisateur déjà authentifié : impossible de créer le premier administrateur via l'API. Le service `seed` contourne le problème en SQL, il ne le corrige pas — voir la [section 5](#5-créer-le-premier-compte). |
| **L'URL de l'API est en dur** | `http://localhost:8080` est écrit dans les trois services Angular, pas dans `environment.ts`. |
| **Le secret JWT est en dur** | `JwtUtil.SECRET_KEY`, en clair dans le code versionné. |
| **`POST /admin/users` n'a pas de contrôle de rôle** | Son `@PreAuthorize("hasRole('Admin')")` est commenté. N'importe quel utilisateur authentifié — y compris un simple `User` — peut créer un compte **et lui donner le rôle Admin**. |
| **Deux URL, deux protections** | `/admin/books/` (avec slash final) est ouvert à tous, `/admin/books` exige un jeton. La même ressource, deux niveaux d'accès. |
| **Un emprunt écrit dans deux tables sans transaction** | `BorrowController` enregistre le `Borrow` puis décrémente `noOfCopies`, sans `@Transactional`. |

> Ne « corrigez » rien avant qu'on en parle en séance : ces points sont les
> exercices, pas des bugs à masquer.

---

## 3. Arborescence

```
bibliothèque/
├── bibliotheque-backend/           API REST Spring Boot — port 8080
│   ├── Dockerfile                  build multi-étages : Maven -> JRE 17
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
│       │   │   ├── OpenApiConfiguration.java         décrit l'API pour Swagger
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
│   ├── Dockerfile                  build multi-étages : Node 16 -> nginx
│   ├── nginx.conf                  sert l'app sur 4200, renvoie index.html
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
├── docker-compose.yml              base, backend, frontend, seed
├── db/                             amorçage : seed.sql + seed.sh
├── postman/                        collection Postman de l'API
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

### 4.1 Tout d'un coup, avec Docker

Depuis la racine du dépôt :

```bash
docker compose up --build
```

Quatre services :

| Service | Conteneur | Port (hôte) | Rôle |
|---|---|---|---|
| `postgres-db` | `bibliotheque-db` | **5433** | PostgreSQL 15, base `bibliotheque` |
| `backend` | `bibliotheque-backend` | **8080** | l'API Spring Boot |
| `frontend` | `bibliotheque-frontend` | **4200** | l'interface Angular, servie par nginx |
| `seed` | `bibliotheque-seed` | — | insère le compte admin et quelques livres, puis s'arrête ([section 5](#5-créer-le-premier-compte)) |

Vérifiez :

```bash
docker compose ps               # les trois premiers Up, la base Healthy
```

`seed` n'apparaît pas dans `docker compose ps` : c'est normal, il a fini son
travail et s'est arrêté. `docker compose ps -a` le montre en `Exited (0)`.

Puis ouvrez **http://localhost:4200**.

Trois détails à comprendre plutôt qu'à recopier :

* **Le port 5433, pas 5432.** Le compose publie `5433:5432` parce que 5432 est
  souvent déjà pris par un PostgreSQL installé sur la machine. À l'intérieur du
  réseau Docker, c'est bien 5432 que le backend contacte.
* **Le backend attend la base.** `depends_on` seul n'attend que le démarrage du
  conteneur ; c'est la condition `service_healthy`, adossée au `pg_isready` du
  healthcheck, qui attend que PostgreSQL accepte réellement les connexions.
* **`localhost:8080` dans le frontend est correct.** Ce code s'exécute dans le
  **navigateur**, pas dans le conteneur : `localhost` y désigne votre machine,
  où le backend est publié sur 8080. Le remplacer par `backend:8080` (le nom
  DNS interne à Docker) casserait tout, sans le moindre message d'erreur côté
  serveur.

Pour arrêter :

```bash
docker compose down             # arrête, garde les données
docker compose down -v          # arrête ET supprime le volume : base repartie de zéro
```

### 4.2 Lancer le backend hors Docker

Utile pour déboguer depuis l'IDE. La base, elle, reste dans son conteneur :

```bash
docker compose up -d postgres-db

cd bibliotheque-backend
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/bibliotheque \
SPRING_DATASOURCE_PASSWORD=postgrespassword \
./mvnw spring-boot:run          # Windows : mvnw.cmd spring-boot:run
```

Les variables sont nécessaires :
[`application.properties`](bibliotheque-backend/src/main/resources/application.properties)
pointe sur `localhost:5432`, alors que le conteneur publie **5433**. Spring Boot
donne la priorité aux variables d'environnement sur le fichier — c'est le même
mécanisme que celui employé par le compose.

Si le port 8080 est refusé, c'est que le backend conteneurisé tourne déjà :
`docker compose stop backend`.

Au démarrage, `spring.jpa.hibernate.ddl-auto=update` demande à Hibernate de
créer les tables manquantes. Vérifiez-le tout de suite (section 4.4).

### 4.3 Lancer le frontend hors Docker

```bash
cd bibliotheque-frontend
npm install
npm start                       # équivaut à : ng serve
```

> **Angular 14 refuse Node 20 et au-delà.** Sur une machine en Node 20/22,
> `ng serve` s'arrête sur une erreur de version. Passez en Node 16 (`nvm use 16`)
> ou utilisez le conteneur de la section 4.1, dont le `Dockerfile` compile sur
> Node 16 quoi qu'il arrive.

L'interface est sur **http://localhost:4200**. Elle appelle le backend sur le
port 8080 : les deux doivent tourner en même temps.

### 4.4 Se connecter à la base et lister les tables

```bash
docker exec -it bibliotheque-db psql -U postgres -d bibliotheque
```

Une fois dans `psql` :

```
\dt              -- lister les tables
\d books         -- décrire une table
\ds              -- lister les séquences
\q               -- quitter
```

Vous devez voir `books`, `borrow`, `role`, `user_role`, `users`. Si la liste est
vide, le backend n'a pas encore démarré : c'est lui qui crée les tables, pas
PostgreSQL.

Sans entrer dans `psql`, en une commande :

```bash
docker exec bibliotheque-db psql -U postgres -d bibliotheque -c '\dt'
```

---

## 5. Créer le premier compte

### 5.1 Automatiquement — le service `seed`

`docker compose up` s'en charge : le service **`seed`** insère le compte
administrateur, les deux rôles et quatre livres, puis s'arrête. Un
`docker compose up` sur une machine vierge donne donc une application
immédiatement utilisable.

```bash
docker compose logs seed        # doit finir par : [seed] terminé
```

Connexion : **admin / admin123**.

Le script est dans [`db/seed.sql`](db/seed.sql), son lanceur dans
[`db/seed.sh`](db/seed.sh). Deux choses valent la lecture :

* **Il attend que les tables existent.** C'est Hibernate, au démarrage du
  backend, qui les crée — pas PostgreSQL. Poser le script dans
  `/docker-entrypoint-initdb.d` ne marcherait pas : à cet instant, aucune table
  n'existe. Le script interroge donc la base en boucle jusqu'à les voir
  apparaître.
* **Chaque insertion est conditionnelle.** Rejouer le script ne crée pas de
  doublon. `docker compose run --rm seed` sur une base déjà peuplée n'insère
  rien et sort en 0.

Pour repartir d'une base vide : `docker compose down -v` puis
`docker compose up`.

### 5.2 À la main — comprendre ce que fait le seed

C'est l'exercice sous-jacent, et ce qu'il faut savoir refaire seul.

Il n'y a aucun utilisateur en base, et `POST /admin/users` exige déjà un token.
Le premier administrateur s'insère donc directement en SQL, **après** le premier
démarrage du backend — sinon les tables n'existent pas encore.

Le mot de passe doit être un hachage **BCrypt** : `WebSecurityConfiguration`
déclare un `BCryptPasswordEncoder`, il n'acceptera jamais un mot de passe en
clair. Le hachage ci-dessous correspond à `admin123`.

Ouvrez une session `psql` (voir [section 4.4](#44-se-connecter-à-la-base-et-lister-les-tables)) :

```bash
docker exec -it bibliotheque-db psql -U postgres -d bibliotheque
```

```sql
-- 1. Regardez d'abord ce qu'Hibernate a réellement créé.
--    Les noms ci-dessous suivent la convention Spring Boot
--    (camelCase -> snake_case), mais vérifiez-les, ne les supposez pas.
--    \dt   puis   \d users   et   \d role

-- 2. Puis insérez, en adaptant aux colonnes que \d vous a montrées.
INSERT INTO role (role_name) VALUES ('Admin'), ('User');

INSERT INTO users (user_id, username, name, password)
VALUES (1, 'admin', 'Administrateur',
        '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696');

INSERT INTO user_role (user_id, role_id)
VALUES (1, (SELECT role_id FROM role WHERE role_name = 'Admin'));

-- 3. Avancez le compteur de la séquence au-delà des identifiants que vous
--    venez de poser à la main, sinon la prochaine création depuis
--    l'application entrera en collision sur user_id = 1.
--    Users et Books sont en GenerationType.AUTO : ils PARTAGENT cette séquence.
SELECT setval('hibernate_sequence', 100);
```

> `hibernate_sequence` est une **séquence** PostgreSQL, pas une table : elle
> n'apparaît pas dans `\dt`, mais dans `\ds`. C'est la différence avec MySQL,
> où le même mécanisme Hibernate produisait une vraie table `hibernate_sequence`
> à mettre à jour avec un `UPDATE`.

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

### Explorer l'API

**Swagger UI — http://localhost:8080/swagger-ui.html**

La documentation est générée à partir du code : elle ne peut pas mentir sur les
routes réellement exposées. La description brute est sur `/v3/api-docs`.

Pour appeler une route protégée depuis Swagger :

1. Dépliez `POST /authenticate`, **Try it out**, envoyez
   `{"username": "admin", "password": "admin123"}`.
2. Copiez la valeur de `jwtToken` dans la réponse.
3. Bouton **Authorize** en haut à droite, collez le jeton **sans** le préfixe
   `Bearer` — Swagger l'ajoute lui-même.

**Postman** — une collection prête à l'emploi est versionnée dans
[`postman/`](postman/). Importez
`postman/bibliotheque.postman_collection.json` : la requête « Se connecter »
range le jeton dans une variable de collection, les autres requêtes en héritent.
Chaque requête documente le code HTTP attendu, y compris les cas d'erreur.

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
