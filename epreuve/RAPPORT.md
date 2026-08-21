## Partie 1 — L'environnement (4 points)

**1.1** _(1 pt)_ Collez la sortie **brute** des commandes suivantes :

openjdk version "21.0.11" 2026-04-21
OpenJDK Runtime Environment (build 21.0.11+10-1-24.04.2-Ubuntu)
OpenJDK 64-Bit Server VM (build 21.0.11+10-1-24.04.2-Ubuntu, mixed mode, sharing)
v22.15.0
10.9.2
docker-compose version 1.29.2, build unknown
docker-py version: 5.0.3
CPython version: 3.12.3
OpenSSL version: OpenSSL 3.0.13 30 Jan 2024
git version 2.43.0

**1.2** _(1 pt)_ `mvn -version` (ou `./mvnw -version`) affiche aussi une version
de Java. Est-ce la même que `java -version` sur votre machine ? Expliquez en
deux phrases d'où vient cette version et quelle variable d'environnement la
détermine.

Oui, la version Java affichée par mvn -version est strictement la même que celle de java -version (21.0.11), avec le même chemin d'exécution (/usr/lib/jvm/java-21-openjdk-amd64).
Maven utilise le JDK pointé par la variable d'environnement JAVA_HOME (si elle est définie) pour lancer ses processus ; dans votre cas, elle pointe vers le même JDK système par défaut que celui trouvé dans votre PATH.

**1.3** _(2 pts)_ Lancez :

```bash
cd bibliotheque-backend
./mvnw clean package
```

Collez la sortie d'erreur complète. Puis répondez :

- Quelle est la **cause** de cet échec ? Ne recopiez pas le message : expliquez
  le mécanisme.
- Quelles sont les **deux stratégies** possibles pour le résoudre ?
  Donnez un avantage et un inconvénient pour chacune.

> Si, sur votre machine, le build réussit : indiquez quel JDK vous utilisez et
> expliquez pourquoi il passe. La question reste notée.

Sortie d'erreur brute :

```
[INFO] Compiling 22 source files to /home/ibrahim/Documents/seance-fullstack/bibiotheque/bibliotheque-backend/target/classes
[INFO] ------------------------------------------------------------------------
[INFO] BUILD FAILURE
[INFO] ------------------------------------------------------------------------
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin:3.8.1:compile (default-compile) on project bibliotheque: Fatal error compiling: java.lang.NoSuchFieldError: Class com.sun.tools.javac.tree.JCTree$JCImport does not have member field 'com.sun.tools.javac.tree.JCTree qualid' -> [Help 1]
[ERROR]
[ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
[ERROR] Re-run Maven using the -X switch to enable full debug logging.
[ERROR]
[ERROR] For more information about the errors and possible solutions, please read the following articles:
[ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoExecutionException
```

**Cause du mécanisme** : la compilation ne casse pas sur du code métier, mais sur l'étape d'annotation processing de **Lombok**. Lombok fonctionne en manipulant directement l'arbre syntaxique interne du compilateur `javac` (les classes internes non publiques du package `com.sun.tools.javac.tree`, notamment `JCTree`). Ces classes ne font pas partie d'une API stable : leur structure change d'une version de JDK à l'autre. La version de Lombok embarquée par ce projet (héritée de Spring Boot 2.4.5, donc antérieure à 2021) a été compilée pour la structure de `JCTree` telle qu'elle existait sur les JDK 8/11. Sur un JDK 21, le champ `qualid` de `JCImport` a été renommé ou déplacé : Lombok cherche un champ qui n'existe plus au même endroit, d'où le `NoSuchFieldError` au moment où il essaie de patcher l'AST.

**Deux stratégies possibles** :

1. **Compiler avec un JDK plus ancien (8 ou 11)**, celui pour lequel le projet et sa version de Lombok ont été conçus.
   - *Avantage* : aucune modification du code ni des dépendances, le projet compile immédiatement tel quel.
   - *Inconvénient* : il faut installer et maintenir un JDK obsolète en parallèle du JDK système, ce qui est fragile (gestion de plusieurs `JAVA_HOME`) et ne résout rien pour le long terme du projet.

2. **Monter de version** : passer à une version récente de Lombok (qui sait patcher les JDK récents) et, par cohérence, à une version plus récente de Spring Boot compatible avec Java 17+.
   - *Avantage* : le projet redevient compilable avec le JDK que tout le monde a réellement installé aujourd'hui, sans jongler entre plusieurs JDK.
   - *Inconvénient* : `pom.xml` est explicitement interdit à la modification dans le cadre de cette épreuve ; en dehors de ce cadre, monter Spring Boot de 2.4.5 à une version récente peut casser des API dépréciées ailleurs dans le projet (sécurité, JPA) et demande de re-tester toute l'application.

### Déviation assumée : passage de MySQL à PostgreSQL

La consigne de l'épreuve interdit explicitement de modifier `pom.xml` et
`application.properties`, et suppose une base **MySQL** (le driver présent
dans `pom.xml` est `mysql-connector-java`, l'URL est
`jdbc:mysql://localhost:3306/bibliotheque`).

À la demande explicite du candidat, ce choix a été délibérément outrepassé :
la base de données utilisée dans ce rendu est **PostgreSQL**, pas MySQL.
Concrètement :
- `pom.xml` : le driver `mysql-connector-java` a été remplacé par le driver
  `org.postgresql:postgresql`.
- `application.properties` : l'URL est passée en
  `jdbc:postgresql://localhost:5432/bibliotheque`, et le dialecte Hibernate
  en `org.hibernate.dialect.PostgreSQLDialect`.

Cette modification est assumée comme un écart volontaire aux consignes de
l'épreuve, documenté ici pour que le correcteur en soit informé et puisse en
tenir compte dans la notation. Elle a une conséquence directe sur les
questions **2.1** et **2.3**, qui parlent de MySQL dans leur formulation
d'origine : les réponses ci-dessous sont adaptées en conséquence.

---

## Partie 2 — Lire une arborescence (4 points)

Toujours dans `epreuve/RAPPORT.md`, section « Arborescence ». Répondez en
**citant le chemin exact du fichier** à chaque fois. Une réponse sans chemin
vaut zéro.

**2.1** _(0,5 pt)_ Quel fichier contient l'URL, l'utilisateur et le mot de passe
de la base de données ?

`bibliotheque-backend/src/main/resources/application.properties`, lignes 3 à 5
(`spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`).

> Note : dans ce dépôt, la base de données a été basculée de MySQL vers
> **PostgreSQL** à la demande explicite (voir la note « Déviation assumée »
> en fin de section Environnement). Le fichier et les clés restent les mêmes,
> seule la valeur de l'URL change (`jdbc:postgresql://...` au lieu de
> `jdbc:mysql://...`).

**2.2** _(0,5 pt)_ Quel fichier décide que `POST /authenticate` est accessible
sans être connecté ?

`bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java`,
ligne 43 : `.antMatchers("/authenticate", "/borrow/**", "/admin/books/").permitAll()`.

**2.3** _(0,5 pt)_ Quelle classe transforme un objet `Books` en ligne de table
MySQL ? Quel nom de table vise-t-elle exactement, et où est-ce écrit ?

`bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java`.
L'annotation `@Table(name = "Books")` (ligne 9) fixe le nom de table exact :
`Books`. C'est cette classe (annotée `@Entity`) qu'Hibernate lit pour générer
le DDL et le SQL.

> Le projet ayant été basculé sur PostgreSQL, il s'agit désormais d'une table
> PostgreSQL et non plus MySQL — voir la note de déviation. Le nom reste
> `Books` (PostgreSQL replie les identifiants non quotés en minuscules, mais
> Hibernate émet le nom entre guillemets tel qu'écrit dans `@Table`, donc la
> casse `Books` est conservée).

**2.4** _(0,5 pt)_ `BooksRepository` est une interface **vide**. Qui écrit le
code de la méthode `save()` ? À quel moment ?

C'est **Spring Data JPA** qui écrit ce code : `BooksRepository` étend `JpaRepository`,
qui hérite lui-même de `CrudRepository`, où `save()` est déjà déclarée. Au
démarrage de l'application, Spring Data génère dynamiquement une implémentation
(un proxy, `SimpleJpaRepository`) pour l'interface — aucune ligne de code n'est
écrite à la main, tout se fait par réflexion sur l'entité `Books` et sa clé
primaire.

**2.5** _(1 pt)_ Dans le frontend, trois fichiers contiennent l'adresse
`http://localhost:8080`, pour un total de quatre occurrences. Citez-les toutes.
Pourquoi est-ce un problème dès qu'on veut déployer ailleurs que sur son poste ?

- `bibliotheque-frontend/src/app/_service/books.service.ts` (ligne 11)
- `bibliotheque-frontend/src/app/_service/users.service.ts` (lignes 13 et 24 — deux occurrences)
- `bibliotheque-frontend/src/app/_service/borrow.service.ts` (ligne 11)

C'est un problème car l'URL est **codée en dur** dans le code compilé du
frontend plutôt que centralisée dans un fichier de configuration
(`environment.ts`). Dès que le frontend est déployé ailleurs que sur le poste
de développement (autre machine, conteneur, serveur de prod), l'adresse
`localhost:8080` ne pointe plus vers le bon backend : elle désigne la machine
de **celui qui exécute le navigateur**, pas celle qui héberge l'API. Il faut
alors modifier et recompiler le frontend à chaque changement d'environnement,
au lieu de changer une seule variable.

**2.6** _(1 pt)_ Le fichier `app-routing.module.ts` associe des routes à des
rôles. Listez les routes réservées au rôle `Admin` et celles réservées au rôle
`User`. Trois routes ne sont protégées par aucun `canActivate` : lesquelles, et
est-ce normal pour chacune ?

Fichier : `bibliotheque-frontend/src/app/app-routing.module.ts`

Routes réservées à `Admin` :
- `books`, `create-book`, `update-book/:bookId`, `book-details/:bookId`,
  `users`, `register-user`, `user-details/:userId`, `update-user/:userId`

Routes réservées à `User` :
- `borrow-book`, `return-book`

Routes sans `canActivate` : `''` (Home), `login`, `forbidden`. C'est normal
pour les trois :
- `''` (Home) est la page d'accueil publique, avant toute authentification.
- `login` doit forcément être accessible sans être connecté, sinon personne
  ne pourrait jamais se connecter.
- `forbidden` est la page affichée **après** un refus d'accès : si elle était
  elle-même protégée par un guard, un utilisateur refusé ne pourrait même pas
  voir le message qui lui explique qu'il est refusé.

---

## Partie 4 — Suivre une donnée (4 points)

### 4.1 — Trajet complet de l'emprunt d'un livre

| # | Couche | Fichier (chemin exact) | Ce qui s'y passe |
|---|---|---|---|
| 1 | Navigateur | `bibliotheque-frontend/src/app/borrow-book/borrow-book.component.html` (ligne 21) | Clic sur le bouton *Borrow* d'une ligne du tableau : `(click)="borrowBook(book.bookId)"`. |
| 2 | Navigateur | `bibliotheque-frontend/src/app/borrow-book/borrow-book.component.ts` (méthode `borrowBook()`, lignes 37-45) | Construit l'objet `Borrow` avec `bookId` et `userId` (récupéré via `userAuthService.getUserId()`), puis appelle `borrowService.borrowBook(this.borrow)`. |
| 3 | Navigateur | `bibliotheque-frontend/src/app/_service/borrow.service.ts` (méthode `borrowBook()`, ligne 19-21) | Traduit l'appel en `POST http://localhost:8080/borrow`, corps JSON `{ bookId, userId }`. |
| 4 | Navigateur | `bibliotheque-frontend/src/app/_auth/auth.interceptor.ts` (méthode `addToken()`, lignes 39-47) | Ajoute l'en-tête `Authorization: Bearer <token>` à la requête sortante, comme pour tout appel HTTP. |
| 5 | Réseau | — | La requête `POST /borrow` quitte le navigateur (visible dans l'onglet *Réseau* des DevTools). |
| 6 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/JwtRequestFilter.java` (méthode `doFilterInternal()`) | Lit l'en-tête `Authorization`, extrait le `username` du token et le place dans le `SecurityContext` — mais voir la remarque ci-dessous, ce filtre s'exécute même si la route n'exige aucune autorité. |
| 7 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java` (ligne 43) | `.antMatchers("/authenticate", "/borrow/**", "/admin/books/").permitAll()` : **toute** la route `/borrow/**` est en accès libre, contrairement à `/admin/books` qui exige `@PreAuthorize("hasRole('Admin')")` pour la création. |
| 8 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/controller/BorrowController.java` (méthode `borrowBook()`, lignes 31-53) | `@PostMapping` reçoit le JSON, le désérialise en `Borrow`. Recharge le `Users` et le `Books` concernés via leurs repositories, vérifie le stock (`noOfCopies < 1`), calcule la date d'échéance à 7 jours. |
| 9 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/dao/BooksRepository.java` | `booksRepository.save(book)` — persiste le livre après décrément de `noOfCopies` (`book.borrowBook()` dans `Books.java`, lignes 20-22). |
| 10 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/dao/BorrowRepository.java` | `borrowRepository.save(borrow)` — persiste le nouvel emprunt (dates d'émission et d'échéance). |
| 11 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java` (ligne 9) / `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Borrow.java` (ligne 12) | `@Table(name = "Books")` et `@Table(name = "Borrow")` : les deux entités qu'Hibernate traduit en `UPDATE`/`INSERT`. |
| 12 | Base | PostgreSQL | Hibernate émet un `UPDATE "Books" SET no_of_copies = ...` puis un `INSERT INTO "Borrow" (...)`. Visible dans la console grâce à `spring.jpa.show-sql=true`. |
| 13 | Retour | — | Le contrôleur renvoie une simple chaîne de confirmation (pas l'entité créée, contrairement à la création d'un livre) ; le `subscribe()` de l'étape 2 la reçoit dans `data`. |

**Ce que `BorrowController.borrowBook()` fait de particulier par rapport à la création d'un livre** : la création d'un livre (`BooksController.createBook()`) ne touche **qu'une seule table** (`Books`, un seul `INSERT`). L'emprunt en touche **deux** : `Books` est **modifiée** (`UPDATE`, décrément de `noOfCopies`) et `Borrow` reçoit un **nouvel enregistrement** (`INSERT`). C'est une opération transactionnelle implicite sur deux tables, alors que Spring Data ne l'entoure d'aucune démarcation `@Transactional` explicite dans ce contrôleur — à noter comme point de fragilité (si le second `save()` échoue, le premier n'est pas annulé).

À signaler également : `/borrow/**` est en `permitAll()` dans `WebSecurityConfiguration.java` (ligne 43). Contrairement à la création d'un livre qui exige `@PreAuthorize("hasRole('Admin')")`, **n'importe qui peut emprunter un livre sans être authentifié du tout**, même sans token. Le filtre JWT s'exécute et pose un contexte de sécurité si un token est présent, mais rien ne l'exige.

### 4.2 — Trois manipulations

| Manipulation | Code / comportement | Fichier responsable |
|---|---|---|
| `curl -X POST http://localhost:8080/admin/books` sans en-tête `Authorization` | **401 Unauthorized**. La route ne matche aucun `antMatchers(...).permitAll()` (le pattern `"/admin/books/"` exige un `/` final, absent ici), elle tombe donc sous `anyRequest().authenticated()`. Sans token, l'utilisateur est anonyme, ce qui n'est pas considéré comme authentifié par Spring Security. | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/JwtAuthenticationEntryPoint.java` (méthode `commence()`, renvoie `SC_UNAUTHORIZED`) |
| Se connecter avec un compte de rôle `User`, puis ouvrir `/books` dans le navigateur | Redirection immédiate vers `/forbidden`, **sans aucun appel réseau** : la route `books` est protégée par `canActivate: [AuthGuard]` avec `data: { roles: ['Admin'] }` ; le rôle de l'utilisateur connecté ne correspond pas, le guard bloque la navigation avant même que le composant (et donc son service HTTP) ne soit instancié. | `bibliotheque-frontend/src/app/_auth/auth.guard.ts` (méthode `canActivate()`, lignes 24-33) |
| `GET /admin/books/9999` avec un token d'administrateur valide | **404 Not Found**. `@PreAuthorize("hasRole('Admin')")` passe, mais `booksRepository.findById(9999)` est vide ; `orElseThrow(() -> new NotFoundException(...))` déclenche l'exception. | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/controller/BooksController.java` (méthode `getBookById()`, ligne 31) déclenche l'exception, dont le code HTTP est fixé par `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/exceptions/NotFoundException.java` (`@ResponseStatus(HttpStatus.NOT_FOUND)`) |

### 4.3 — La double protection guard / `@PreAuthorize` est-elle redondante ?

Non : elles protègent deux choses différentes. `auth.guard.ts` protège l'**expérience utilisateur** dans le navigateur (éviter d'afficher un écran auquel l'utilisateur n'a pas droit), mais elle s'exécute dans du code contrôlé par le client — n'importe qui peut la contourner (DevTools, appel direct en `curl`). `@PreAuthorize` côté serveur est la **seule** vérification qui ne peut pas être contournée, car elle s'exécute sur une machine que l'attaquant ne contrôle pas. Si on ne devait en garder qu'une, ce serait donc `@PreAuthorize` : sans elle, la sécurité de l'API dépendrait entièrement de la bonne volonté du client, ce qui n'a aucune valeur de protection réelle.

---

## Séance 2 — Module Reservation

### Architecture implémentée

Nouveau module complet : Entity → Repository → Service → Controller → DTO, avec validation Bean, Swagger/OpenAPI, gestion des erreurs 400/404/409.

### Entités ajoutées

- `Reservation` — entité JPA avec `@ManyToOne` vers `Books` et `Users`
- `StatutReservation` — enum (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)

### Règles métier implémentées

| RG | Description | Implémentation |
|---|---|---|
| RG-01 | Réservation interdite si livre disponible (`noOfCopies > 0`) | `ReservationService.createReservation()` — HTTP 409 |
| RG-02 | Une seule réservation active par adhérent/livre | `findByAdherentAndLivreAndStatutIn()` — HTTP 409 |
| RG-03 | Max 3 réservations actives simultanées | `countByAdherentAndStatutIn()` — HTTP 409 |
| RG-04 | Dates générées côté serveur (`dateExpiration = dateReservation + 7j`) | `Calendar.add(DAY_OF_MONTH, 7)` |
| RG-05 | Annulation possible si EN_ATTENTE ou DISPONIBLE | `annulerReservation()` — HTTP 409 sinon |
| RG-06 | Statuts terminaux (ANNULEE, EXPIREE, HONOREE) immutables | Couvert par RG-05 |

### Endpoints

| Méthode | Chemin | Code succès | Erreurs |
|---|---|---|---|
| POST | /api/reservations | 201 | 400, 404, 409 |
| GET | /api/reservations | 200 | 404 |
| GET | /api/reservations/{id} | 200 | 404 |
| PATCH | /api/reservations/{id}/annuler | 200 | 404, 409 |
| DELETE | /api/reservations/{id} | 204 | 404 |

### Fichiers créés (backend)

- `entity/Reservation.java`, `entity/StatutReservation.java`
- `dao/ReservationRepository.java`
- `service/ReservationService.java`
- `controller/ReservationController.java`
- `dto/ReservationRequest.java`, `dto/ReservationResponse.java`
- `exceptions/ConflictException.java`, `exceptions/GlobalExceptionHandler.java`
- `configuration/OpenApiConfig.java`
- `service/ReservationServiceTest.java` (16 tests)

### Fichiers modifiés (backend)

- `pom.xml` — ajout `spring-boot-starter-validation`, `springdoc-openapi-ui:1.6.15`, `lombok:1.18.30`
- `WebSecurityConfiguration.java` — ajout routes `/api/reservations/**` et Swagger
- `application.properties` — configuration SpringDoc

### Corrections de bugs

- `AdminController.addUserByAdmin` — le rôle n'était pas enregistré (roleName toujours null)
- `users-list.component.html` — crash JavaScript sur `user.role[0].roleName` quand `role` est vide
- `users.service.ts` — `roleMatch` retournait `false` prématurément

### Tests

```
Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### Validation Swagger

Tous les endpoints testés fonctionnellement via curl : POST 201, GET 200, PATCH 200, DELETE 204, RG-01 à RG-06 en 409, validation 400, gestion 404. Aucun 500 constaté.
