# Épreuve Séance 1 — Rapport

**Nom Prénom :** _(à compléter)_

---

## Environnement

### 1.1 — Sorties brutes

> ⚠️ À COMPLÉTER PAR TOI : lance ces 5 commandes sur TA machine et colle les
> sorties telles quelles. Ce sont les tiennes qui comptent, pas les miennes —
> les versions installées diffèrent d'un poste à l'autre.

```
$ java -version


$ node -v


$ npm -v


$ docker compose version


$ git --version

```

### 1.2 — `mvn -version` et la variable d'environnement

```
$ ./mvnw -version

```

_(Réponds ici, en deux phrases, en comparant avec 1.1 : Maven utilise le JDK
pointé par la variable d'environnement `JAVA_HOME` — si elle n'est pas
définie, il retombe sur le premier `java` trouvé dans le `PATH`. C'est pour ça
que la version peut différer de celle de `java -version` si tu as plusieurs
JDK installés.)_

### 1.3 — `./mvnw clean package`

```
$ cd bibliotheque-backend
$ ./mvnw clean package

[COLLE ICI LA SORTIE D'ERREUR COMPLÈTE OBTENUE SUR TA MACHINE]
```

**Cause du mécanisme :**
Lombok génère du code (getters/setters, `equals`, `toString`... via `@Data`)
en manipulant directement l'arbre de syntaxe interne du compilateur `javac`
(les classes `com.sun.tools.javac.tree.*`). Ce ne sont pas des classes d'API
publique stable : leur structure change d'une version de JDK à l'autre. La
version de Lombok embarquée par ce projet (héritée de Spring Boot 2.4.5, fin
2020) a été écrite pour l'AST de javac 8/11. Sur un JDK 17+, le champ
`qualid` que Lombok essaie de lire n'existe plus sous la même forme, d'où le
`NoSuchFieldError` au moment où l'annotation processor tourne pendant la
compilation.

**Deux stratégies possibles :**

| Stratégie | Avantage | Inconvénient |
|---|---|---|
| Installer un JDK 8 ou 11 en parallèle et compiler ce projet avec (`JAVA_HOME` dédié) | Aucune modification du projet | Il faut gérer plusieurs JDK sur la machine et penser à switcher — source d'erreurs |
| Monter la version de Lombok dans `pom.xml` vers une version récente (1.18.x) compatible JDK 17+ | Le projet compile avec un JDK moderne, plus simple à maintenir à long terme | Interdit par la consigne de cette épreuve (« vous ne modifiez pas pom.xml ») — envisagée mais non appliquée ici |

> Sur cette machine de préparation, le build a été fait avec un JDK 11 côté
> Docker (voir Dockerfile backend) précisément pour éviter ce problème sans
> toucher au pom.xml.

---

## Arborescence

**2.1** — Le fichier `bibliotheque-backend/src/main/resources/application.properties`
contient l'URL (`spring.datasource.url`), l'utilisateur (`spring.datasource.username`)
et le mot de passe (`spring.datasource.password`) de la base.

**2.2** — `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java`,
dans la méthode `configure(HttpSecurity)` : la ligne
`.antMatchers("/authenticate", "/borrow/**", "/admin/books/").permitAll()`
autorise `/authenticate` sans authentification.

**2.3** — La classe `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java`,
annotée `@Entity`. Le nom de table visé est **`Books`**, écrit explicitement
dans `@Table(name = "Books")` juste au-dessus de la déclaration de la classe.

**2.4** — C'est **Spring Data JPA** qui génère l'implémentation de `save()` (et
de toutes les méthodes héritées de `JpaRepository`), au démarrage de
l'application : le framework crée un proxy dynamique à partir de l'interface
`BooksRepository`, sans qu'aucun développeur n'écrive cette implémentation.

**2.5** — 4 occurrences dans 3 fichiers, tous dans `bibliotheque-frontend/src/app/_service/` :
- `books.service.ts` (1 occurrence : `baseURL`)
- `users.service.ts` (2 occurrences : `baseURL` + l'appel dans la méthode de login vers `/authenticate`)
- `borrow.service.ts` (1 occurrence : `baseURL`)

Problème : l'URL est codée en dur dans le code source au lieu d'être dans
`environment.ts`. Dès qu'on déploie l'application ailleurs qu'en local (via
Docker, sur un serveur), il faut modifier ces fichiers `.ts` et **recompiler**
tout le frontend, alors qu'avec `environment.ts` un seul fichier de
configuration suffirait par environnement (dev / prod).

**2.6** —
- Routes réservées à `Admin` : `books`, `create-book`, `update-book/:bookId`,
  `book-details/:bookId`, `users`, `register-user`, `user-details/:userId`,
  `update-user/:userId`.
- Routes réservées à `User` : `borrow-book`, `return-book`.
- Routes sans `canActivate` : `''` (Home — normal, page d'accueil publique),
  `login` (normal, il faut pouvoir s'y rendre sans être déjà connecté),
  `forbidden` (normal, sinon on créerait une boucle : refuser l'accès à la
  page qui affiche justement le refus d'accès).

---

## Faire tourner l'ensemble (Docker)

_(Voir `docker-compose.yml` à la racine, `bibliotheque-backend/Dockerfile`,
`bibliotheque-frontend/Dockerfile`.)_

Points clés à savoir expliquer à l'oral :
- Le build backend utilise un JDK 11 (`maven:3.8.6-eclipse-temurin-11`), pas
  un JDK 17+, précisément pour éviter le problème de la partie 1.3 sans
  toucher au `pom.xml`.
- `http://localhost:8080` dans le code Angular s'exécute **dans le
  navigateur de l'utilisateur**, pas dans le conteneur frontend. La seule
  solution possible sans modifier les fichiers `.ts` (interdit par le sujet)
  est de **publier le port 8080 du backend sur l'hôte** — ainsi
  `localhost:8080` vu du navigateur atteint bien le conteneur backend.
- À l'inverse, **entre conteneurs** (backend → db), `localhost` ne
  fonctionnerait pas : chaque conteneur a son propre espace réseau. On utilise
  le nom du service Docker (`db`) comme hostname, résolu via le réseau
  interne créé automatiquement par Compose.
- Le mot de passe ne figure dans aucun `Dockerfile` : il passe par la
  variable `DB_ROOT_PASSWORD`, définie dans un fichier `.env` local
  (non versionné, voir `.env.example` et `.gitignore`).
- `depends_on: condition: service_healthy` sur `db` empêche le backend de
  démarrer avant que MySQL réponde réellement (pas juste que le conteneur
  ait démarré) — un `healthcheck` basé sur `mysqladmin ping` le vérifie.
- Le volume nommé `db_data` fait survivre les données à un
  `docker compose down` (sans `-v`).

_(Compléter avec tes captures dans `epreuve/captures/` :
`docker-compose-ps.png` et `application.png`.)_

---

## Trajet

### 4.1 — L'emprunt d'un livre, du clic à la base

| # | Couche | Fichier (chemin exact) | Ce qui s'y passe |
|---|---|---|---|
| 1 | Navigateur | `bibliotheque-frontend/src/app/borrow-book/borrow-book.component.html` | L'utilisateur choisit un livre dans la liste et clique sur "Emprunter". |
| 2 | Navigateur | `bibliotheque-frontend/src/app/borrow-book/borrow-book.component.ts` | `borrowBook(bookId)` renseigne `this.borrow.bookId` et `this.borrow.userId` (récupéré via `userAuthService.getUserId()`), puis appelle `borrowService.borrowBook(this.borrow)`. |
| 3 | Navigateur | `bibliotheque-frontend/src/app/_service/borrow.service.ts` | Traduit l'appel en `POST http://localhost:8080/borrow`, objet `Borrow` sérialisé en JSON. |
| 4 | Navigateur | `bibliotheque-frontend/src/app/_auth/auth.interceptor.ts` | Ajoute l'en-tête `Authorization: Bearer <token>` à la requête sortante. |
| 5 | Backend | `bibliotheque-backend/.../configuration/CorsConfiguration.java` | Autorise l'origine `http://localhost:4200`. |
| 6 | Backend | `bibliotheque-backend/.../configuration/JwtRequestFilter.java` | Lit le token, en extrait le `username`, peuple le `SecurityContext`. |
| 7 | Backend | `bibliotheque-backend/.../configuration/WebSecurityConfiguration.java` | `/borrow/**` est dans les routes `permitAll()` — donc ici la requête passe même sans vérification de rôle (à noter, potentiel défaut, voir bonus). |
| 8 | Backend | `bibliotheque-backend/.../controller/BorrowController.java` | `borrowBook()` : va chercher l'utilisateur (`usersRepository`) **et** le livre (`booksRepository`), vérifie le stock, appelle `book.borrowBook()` (décrémente `noOfCopies`), sauvegarde le livre, calcule la date d'échéance à 7 jours, puis sauvegarde l'emprunt. |
| 9 | Backend | `bibliotheque-backend/.../dao/BooksRepository.java` et `dao/BorrowRepository.java` | `save()` généré par Spring Data JPA pour chacun des deux repositories. |
| 10 | Backend | `bibliotheque-backend/.../entity/Books.java` et `entity/Borrow.java` | Décrivent respectivement les tables `Books` et `Borrow` visées par Hibernate. |
| 11 | Base | MySQL | Hibernate émet **deux** requêtes : un `UPDATE` sur `Books` (nouveau `noOfCopies`) et un `INSERT` sur `Borrow` (nouvel emprunt). Visible via `spring.jpa.show-sql=true`. |
| 12 | Retour | — | Le contrôleur renvoie une chaîne de confirmation ; le `subscribe()` de l'étape 2 se déclenche. |

**Différence par rapport à la création d'un livre :** `BorrowController.borrowBook()`
modifie **deux tables** dans la même requête (`Books` pour décrémenter le
stock, `Borrow` pour enregistrer l'emprunt), alors que la création d'un livre
(`BooksController.createBook()`) n'en touche qu'une seule (`Books`).

### 4.2 — Les trois manipulations

| Manipulation | Code / comportement | Fichier responsable |
|---|---|---|
| `curl -X POST http://localhost:8080/admin/books` sans `Authorization` | **401 Unauthorized** | `configuration/JwtAuthenticationEntryPoint.java` (`response.sendError(SC_UNAUTHORIZED, ...)`) — déclenché car `POST /admin/books` (sans slash final) ne correspond pas au matcher `permitAll()` de `/admin/books/` (avec slash final) dans `WebSecurityConfiguration.java`, donc tombe dans `.anyRequest().authenticated()`. |
| Connexion avec un compte `User`, puis ouverture de `/books` | **Aucun appel réseau** — redirection immédiate vers `/forbidden` | `_auth/auth.guard.ts` : le `AuthGuard` compare le rôle attendu (`data.roles = ['Admin']` dans `app-routing.module.ts`) au rôle réel de l'utilisateur **avant** même que le composant ne s'affiche et ne déclenche un appel HTTP. |
| `GET /admin/books/9999` avec un token Admin valide | **404 Not Found** | `controller/BooksController.java` (`getBookById`) lève `NotFoundException` si l'id n'existe pas ; `exceptions/NotFoundException.java` porte l'annotation `@ResponseStatus(HttpStatus.NOT_FOUND)` qui traduit automatiquement l'exception en 404. |

### 4.3 — La double protection est-elle redondante ?

Non : elle protège deux choses différentes. `auth.guard.ts` protège
l'**expérience utilisateur** côté navigateur (éviter d'afficher un écran que
l'utilisateur n'a pas le droit de voir), mais elle est entièrement
contournable (DevTools, appel direct à l'API). `@PreAuthorize` côté backend
est la **seule** protection réelle, car c'est le serveur qui contrôle
finalement l'accès aux données. Si on ne devait en garder qu'une, ce serait
donc `@PreAuthorize` : sans elle, n'importe qui pourrait appeler l'API
directement (curl, Postman) et contourner totalement le guard Angular.

---

## Un défaut repéré (bonus +0,5)

`/borrow/**` est dans la liste `permitAll()` de `WebSecurityConfiguration.java`
— c'est-à-dire que **n'importe qui, même sans être authentifié**, peut
emprunter ou rendre un livre pour n'importe quel `userId` de son choix (il
suffit de le passer dans le corps JSON de la requête `POST /borrow`). Risque :
un attaquant non connecté peut vider le stock de livres ou créer des emprunts
au nom d'un autre utilisateur. Correction proposée : retirer `/borrow/**` de
la liste `permitAll()` (il devrait juste demander une authentification, via
`.anyRequest().authenticated()`, comme c'est déjà le cas par défaut pour tout
le reste), et faire en sorte que le `userId` soit déduit du token JWT plutôt
que fourni tel quel par le client.
