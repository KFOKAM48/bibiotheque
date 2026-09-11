<h1 align="center">
    <br>
    Bibliothèque
    <br>
</h1>

[![Spring Boot](https://img.shields.io/badge/Spring-6DB33F?style=for-the-badge&logo=spring&logoColor=white)]()
[![React](https://img.shields.io/badge/React-20232A?style=for-the-badge&logo=react&logoColor=61DAFB)]()
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-336791?style=for-the-badge&logo=postgresql&logoColor=white)]()
[![Hibernate](https://img.shields.io/badge/Hibernate-59666C?style=for-the-badge&logo=Hibernate&logoColor=white)]()
[![Maven](https://img.shields.io/badge/apache_maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)]()
[![Tailwind](https://img.shields.io/badge/Tailwind_CSS-06B6D4?style=for-the-badge&logo=tailwindcss&logoColor=white)]()

Application full-stack de gestion de bibliothèque : **Spring Boot** (API REST) +
**React 19 + Vite** (interface) + **PostgreSQL** (persistance).

> État courant face aux quatre sujets : [`EVALUATION-CONFORMITE.md`](EVALUATION-CONFORMITE.md).
> Interface React : **http://localhost:3000**.

* Deux profils : **Admin** (CRUD livres et utilisateurs) et **User** (emprunter / rendre).
* Authentification par **JWT**.
* Mots de passe chiffrés avec **BCrypt**.
* Redirection vers une page *forbidden* si le rôle n'a pas accès à l'URL.

---

## Sommaire

1. [Prérequis](#1-prérequis)
2. [État du dépôt : ce qui marche, ce qui ne marche pas](#2-état-du-dépôt--ce-qui-marche-ce-qui-ne-marche-pas)
3. [Arborescence](#3-arborescence)
4. [Démarrer le projet](#4-démarrer-le-projet)
5. [Comptes de départ (seed)](#5-comptes-de-départ-seed)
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

> ✅ **Mise à jour** : ce dépôt a depuis été **rendu fonctionnel de bout en bout**
> (voir plus bas). Cette section d'origine liste volontairement les pièges de
> l'exercice ; la plupart sont désormais **résolus** : Docker ajouté,
> PostgreSQL migré, seed `A1..A5`/`B1..B6` préchargé, Swagger disponible.

Ce dépôt est un projet **réel et daté**. Il ne se lance pas tout seul sur une
machine d'aujourd'hui. C'est volontaire : savoir démarrer un projet inconnu,
c'est d'abord savoir diagnostiquer pourquoi il refuse de démarrer.

### Ce qui est déjà là

* Un backend Spring Boot complet : entités, repositories, contrôleurs, sécurité JWT.
* Un frontend React 19 complet : pages, routage protégé et client HTTP JWT.
* Un **seed idempotent** (`DataSeeder`) au premier démarrage : 5 comptes `A1..A5` (A1 = Admin+User, A2-A5 = User, mdp `a1..a5`), 6 livres `B1..B6` (2 exemplaires chacun), et **emprunts préchargés : A3+A4 détient L2-L5** (0 copies restantes, indisponibles).

### Ce qui manque ou coince — c'est votre travail

| Constat | Détail |
|---|---|
| **Backend historique** | Spring Boot 2.4.5 est conservé pour l'exercice ; le build passe sous Java 17/21. |
| **Frontend courant** | React 19 + TypeScript + Vite, servi sur le port 3000. |
| **Docker** | Compose démarre PostgreSQL, le backend et React. |
| **Données initiales** | `DataSeeder` crée A1..A5, B1..B6 et les emprunts de scénario. |
| **Sécurité Réservation** | `User` agit pour lui-même ; `Admin` agit comme bibliothécaire. |

> Ne « corrigez » rien avant qu'on en parle en séance : ces points sont les
> exercices, pas des bugs à masquer.

---

## 3. Arborescence

```
bibliothèque/
├── bibliotheque-backend/       API Spring Boot — port 8080
│   └── src/
│       ├── main/.../
│       │   ├── entity/         entités JPA
│       │   ├── dao/            repositories Spring Data
│       │   ├── service/        métier + contrôles d'accès
│       │   ├── controller/     endpoints REST
│       │   └── configuration/  JWT, Spring Security, CORS, seed
│       └── test/               tests métier et sécurité avec H2
├── react-frontend/             React 19 + Vite — port 3000
│   └── src/
│       ├── pages/              conteneurs d'écran
│       ├── components/         liste, formulaire et composants UI
│       ├── services/           appels API centralisés
│       └── models/             types TypeScript
├── tests/                      scénarios Playwright
├── docker-compose.yml
└── EVALUATION-CONFORMITE.md
```

**La règle à retenir** : côté backend, un dossier = une responsabilité
(`controller` reçoit, `service` décide, `dao` persiste, `entity` représente).
Côté frontend, les pages orchestrent les composants et tout appel réseau vit dans `services/`.

---

## 4. Démarrer le projet

> 💡 **Recommandé** : la méthode **Docker Compose** démarre la base + le backend +
> le frontend en une seule commande, de zéro. (Le CA d'évaluation est construit
> pour fonctionner ainsi.)

### 4.0 — Méthode one-shot Docker (recommandée)

Depuis la racine du projet (`bibiotheque/`) :

```bash
docker compose up --build -d
```

- `db`      : **PostgreSQL 15** (conteneur `bibliotheque-db`, port `5432`).
- `backend` : Spring Boot (conteneur `bibliotheque-backend`, port `8080`).
- `react` : React compilé servi par nginx (conteneur `bibliotheque-react`, port `3000`).

Vérifier le démarrage :

```bash
docker compose ps                       # 3 conteneurs "Up"
docker compose logs backend | grep seed # A1..A5 / B1..B6 / emprunts A3+A4
```

Changer de conteneur/down proprement :

```bash
docker compose down                     # stop + enlève les conteneurs (garde le volume)
docker compose down -v                  # en plus, supprime le volume DB (repart zerstart du seed)
```

> Le backend, en Docker, pointe sur `jdbc:postgresql://db:5432/bibliotheque`
> grâce à `SPRING_DATASOURCE_URL` défini dans `docker-compose.yml`.

### 4.1 — En local (fallback, sans Docker)

La base doit exister et les identifiants doivent correspondre à
[`application.properties`](bibliotheque-backend/src/main/resources/application.properties) —
désormais **PostgreSQL** (`jdbc:postgresql://localhost:5432/bibliotheque`),
utilisateur `bibliotheque`, mot de passe `bibliotheque`.

```bash
docker compose up -d db          # ou un PostgreSQL local
```

### 4.2 — Le backend

```bash
cd bibliotheque-backend
./mvnw spring-boot:run          # Windows : mvnw.cmd spring-boot:run
```

Au démarrage, `spring.jpa.hibernate.ddl-auto=update` demande à Hibernate de
créer les tables manquantes, puis le `DataSeeder` insère les données de
démonstration si la base est vide.

> Si Maven s'arrête sur `NoSuchFieldError ... JCTree$JCImport`, vous compilez
> avec un JDK trop récent pour ce projet.
> Voir la [section 2](#2-état-du-dépôt--ce-qui-marche-ce-qui-ne-marche-pas).

L'API écoute sur **http://localhost:8080**.

### 4.3 Le frontend

```bash
cd react-frontend
npm install
npm run dev
```

L'interface est sur **http://localhost:3000**. Elle appelle le backend sur le
port 8080 : les deux doivent tourner en même temps.

---

## 5. Comptes de départ (seed)

> ✅ **Plus rien à faire à la main** : le `DataSeeder` insère au premier
> démarrage tous les comptes et livres de la démonstration. Aucune insertion SQL
> manuelle n'est nécessaire (contrairement à l'ancienne procédure ci-dessous).

### Comptes préchargés

| Utilisateur | Mot de passe | Rôles |
|---|---|---|
| `A1` | `a1` | Admin + User |
| `A2` | `a2` | User |
| `A3` | `a3` | User |
| `A4` | `a4` | User |
| `A5` | `a5` | User |

Livres : `B1`..`B6` (2 exemplaires chacun). Emprunts préchargés : **L2-L5 (B2-B5) empruntés par A3+A4** (0 copies restantes).

### Tester la connexion (sans navigateur)

```bash
curl -X POST http://localhost:8080/authenticate \
     -H "Content-Type: application/json" \
     -d '{"username":"A1","password":"a1"}'
```

Vous devez recevoir un JSON contenant `jwtToken`. Gardez-le : il sert pour tous
les autres appels.

```bash
curl http://localhost:8080/admin/users -H "Authorization: Bearer <le_token>"
```

> NB : le libellé de la section a changé (c'était « Créer le premier compte »).
> Ancienne procédure SQL conservée ci-dessous pour référence historique.

---

## 6. Le trajet d'une donnée : du clic à la base

C'est l'objectif de la séance. Prenons **la création d'un livre** et suivons-la
couche par couche. Ouvrez les fichiers au fur et à mesure : ne lisez pas ce
tableau passivement.

| # | Où | Fichier | Ce qui se passe |
|---|---|---|---|
| 1 | Navigateur | [`Books.tsx`](react-frontend/src/pages/Books.tsx) | Le formulaire React construit l'objet livre et déclenche sa création. |
| 2 | Frontend | [`booksService.ts`](react-frontend/src/services/booksService.ts) | Traduit l'action en `POST /admin/books`. |
| 3 | Frontend | [`apiClient.ts`](react-frontend/src/services/apiClient.ts) | Ajoute `Authorization: Bearer <token>` à la requête. |
| 4 | Réseau | DevTools | Le corps JSON et le code HTTP sont visibles dans l'onglet Réseau. |
| 5 | Réseau | — | La requête quitte le navigateur. Ouvrez l'onglet *Réseau* des DevTools : vous devez voir le POST, son corps et son en-tête. |
| 6 | Backend | [`CorsConfiguration.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/CorsConfiguration.java) | Autorise l'échange entre React sur 3000 et l'API sur 8080. |
| 7 | Backend | [`JwtRequestFilter.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/JwtRequestFilter.java) | Extrait le token du header, en tire le `username`, recharge l'utilisateur et le pose dans le `SecurityContext`. Filtre exécuté **avant** tout contrôleur. |
| 8 | Backend | [`WebSecurityConfiguration.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java) | Décide si la requête a le droit de continuer. Sans authentification valide → 401 émis par `JwtAuthenticationEntryPoint`. |
| 9 | Backend | [`ReservationController.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/controller/ReservationController.java) | `@PostMapping("/api/reservations")` reçoit le JSON. `ReservationService` applique les RG-01→RG-06. `GlobalExceptionHandler` renvoie les messages d'erreur. |
| 10 | Backend | [`BooksRepository.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/dao/BooksRepository.java) | `save(book)`. L'interface est vide : Spring Data en génère l'implémentation au démarrage. |
| 11 | Backend | [`Books.java`](bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java) | `@Entity` / `@Table(name = "Books")` : c'est cette classe qui dit à Hibernate quelle table et quelles colonnes viser. |
| 12 | Base | PostgreSQL | Hibernate émet l'`INSERT`; `spring.jpa.show-sql=true` permet de l'observer. |
| 13 | Retour | React | L'objet sauvegardé repart en JSON puis la liste est rafraîchie sans recharger la page. |

Le même trajet vaut pour la lecture, la modification et la suppression : seuls
le verbe HTTP et la méthode du repository changent.

**Exercice de lecture** : refaites ce tableau, seul, pour l'emprunt d'un livre
(`borrow-book` → `BorrowController`). Vous y trouverez une différence notable :
le contrôleur y modifie **deux** tables.

---

## 7. Les API

Base : `http://localhost:8080`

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


>FREEBUFF_SESSION = freebuff --continue 2026-08-21T15-42-51.114Z
