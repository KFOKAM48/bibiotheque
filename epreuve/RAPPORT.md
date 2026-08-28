# Épreuve Séance 1 — Remise en route et environnement

**Étudiant** : Karemamana Jean-Marie
**Branche** : `epreuve/karemamana-jean-marie`
**Projet** : gestion de bibliothèque — Spring Boot 2.4.5 + Angular 14 + PostgreSQL 16

---

## Partie 1 — L'environnement

### 1.1 Sortie brute des commandes

```bash
$ java -version
openjdk version "21.0.11" 2026-04-21
OpenJDK Runtime Environment (build 21.0.11+10-1-24.04.2-Ubuntu)
OpenJDK 64-Bit Server VM (build 21.0.11+10-1-24.04.2-Ubuntu, mixed mode, sharing)

$ node -v
v22.23.1

$ npm -v
10.9.8

$ docker compose version
Docker Compose version v5.4.0

$ git --version
git version 2.43.0
```

### 1.2 `./mvnw -version` vs `java -version`

```bash
$ ./mvnw -version
Apache Maven 3.8.5 (3599d3414f046de2324203b78ddcf9b5e4388aa0)
Java version: 21.0.11, vendor: Ubuntu, runtime: /usr/lib/jvm/java-21-openjdk-amd64
```

Les deux commandes affichent la **même version** (21.0.11). La version affichée par
Maven est celle de la JVM qui exécute Maven, déterminée par la variable
d'environnement `JAVA_HOME`. Sur cette machine, `JAVA_HOME` pointe vers
`/usr/lib/jvm/java-21-openjdk-amd64` — c'est pourquoi `java -version` (qui lit le
`PATH`) et `mvnw -version` (qui lit `JAVA_HOME`) concordent. Si les deux
différaient, c'est `JAVA_HOME` qui ferait foi pour Maven.

### 1.3 `./mvnw clean package` — diagnostic

Sortie d'erreur (extrait) :

```
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin:3.8.1:compile (default-compile) on project bibliotheque: Fatal error compiling: java.lang.NoSuchFieldError: Class com.sun.tools.javac.tree.JCTree$JCImport does not have member field 'com.sun.tools.javac.tree.JCTree qualid' -> [Help 1]
```

**Cause du mécanisme** : le projet embarque Lombok **1.18.16** (défini par le
parent Spring Boot 2.4.5). Lombok fonctionne en *annotation processor* : il
manipule l'arbre syntaxique interne du compilateur Java (`com.sun.tools.javac`,
les classes `JCTree`). Or ces classes internes changent à chaque version de
JDK : le champ `qualid` de `JCTree$JCImport` a été déplacé dans les JDK
récents. Lombok 1.18.16, conçu pour Java 8, s'attend à l'ancien emplacement et
plante en plein vol — la compilation s'arrête **avant** la génération du
bytecode. Le code du projet n'est pas en cause : c'est l'outil de compilation
qui est trop ancien pour le JDK 21 de la machine.

**Deux stratégies possibles** :

| Stratégie | Avantage | Inconvénient |
|---|---|---|
| **A. Compiler avec un ancien JDK (11)** | Aucune modification du code ni du `pom.xml` ; image Docker basée sur un JDK 11 | JDK obsolète et hors support ; contredit l'exigence « JDK 17+ » du plan ; le problème reviendra à chaque machine moderne |
| **B. Moderniser le projet** : monter Lombok à **1.18.30** | Compatible JDK 17/21 (les versions demandées en séance) ; solution pérenne ; l'image Docker peut alors utiliser un JDK 17 | Modifie `pom.xml` — modification **interdite** par l'énoncé, donc déclarée ici pour être prise en compte |

**Choix retenu : stratégie B.** L'énoncé interdit de modifier `pom.xml` sans le
déclarer : cette modification (une ligne, `<lombok.version>1.18.30</lombok.version>`)
est jugée **indispensable** pour satisfaire l'exigence « JDK 17+ » du plan de
séance. Le Dockerfile backend passe en conséquence à `maven:3.8.6-eclipse-temurin-17`
/ `eclipse-temurin:17-jre`. Après correction, `./mvnw clean package` compile et
le backend démarre en ~9 s sur JDK 21.

> Note : `application.properties` a aussi été modifié (migration MySQL →
> PostgreSQL demandée par le plan de séance). Les identifiants restent
> surchargeables par variables d'environnement dans `docker-compose.yml`
> (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`),
> ce qui respecte l'esprit de la contrainte « ne pas modifier
> application.properties pour la config Docker ».

---

## Partie 2 — Lire une arborescence

**2.1** — L'URL, l'utilisateur et le mot de passe de la base se trouvent dans
`bibliotheque-backend/src/main/resources/application.properties`
(`spring.datasource.url=jdbc:postgresql://localhost:5432/bibliotheque`,
`username=postgres`, `password=postgres`).

**2.2** — Le fichier qui décide que `POST /authenticate` est accessible sans
être connecté est
`bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java`
(ligne : `.antMatchers("/authenticate", "/borrow/**", "/admin/books/").permitAll()`).

**2.3** — La classe qui transforme un objet `Books` en ligne de table est
`bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java`.
Elle porte `@Entity` et `@Table(name = "Books")`. La table physique créée est
**`books`** (en minuscules) : c'est la stratégie de nommage de Spring Boot
(`SpringPhysicalNamingStrategy`) qui convertit le nom en snake_case/minuscules.
Vérifié dans PostgreSQL : `\dt` affiche bien `books`.

**2.4** — `BooksRepository` est une interface vide
(`bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/dao/BooksRepository.java`).
Le code de `save()` est **généré par Spring Data JPA** : au démarrage de
l'application, Spring fabrique un proxy de l'interface et instancie
`SimpleJpaRepository`, qui fournit les implémentations standard (`save`,
`findAll`, `findById`, `delete`, …). Personne n'écrit ce code à la main.

**2.5** — Les occurrences de `http://localhost:8080` (3 fichiers, 4 occurrences) :

| Fichier | Ligne | Occurrence |
|---|---|---|
| `bibliotheque-frontend/src/app/_service/books.service.ts` | 11 | `baseURL = "http://localhost:8080/admin/books"` |
| `bibliotheque-frontend/src/app/_service/borrow.service.ts` | 11 | `baseURL = "http://localhost:8080/borrow"` |
| `bibliotheque-frontend/src/app/_service/users.service.ts` | 13 | `baseURL = "http://localhost:8080/admin/users"` |
| `bibliotheque-frontend/src/app/_service/users.service.ts` | 24 | `post("http://localhost:8080/authenticate", …)` |

Problème : l'adresse est **en dur** dans le code, pas dans `environment.ts`.
Pour déployer ailleurs que sur son poste (IP de serveur, domaine, HTTPS), il
faudrait modifier quatre endroits du code source et reconstruire le front —
alors qu'une variable d'environnement Angular suffirait. (En local avec Docker,
ce n'est pas bloquant : ce code s'exécute dans le navigateur, et le port 8080
est publié sur l'hôte.)

**2.6** — Routes par rôle dans
`bibliotheque-frontend/src/app/app-routing.module.ts` :

- **Admin** : `books`, `create-book`, `update-book/:bookId`,
  `book-details/:bookId`, `users`, `register-user`, `user-details/:userId`,
  `update-user/:userId`
- **User** : `borrow-book`, `return-book`
- **Sans `canActivate`** : `''` (accueil), `login`, `forbidden` — normal dans
  les trois cas : l'accueil et la page de connexion sont publics, et la page
  *forbidden* doit rester accessible à tous puisque c'est la cible de la
  redirection quand un rôle n'a pas le droit d'entrer.

---

## Partie 3 — Faire tourner l'ensemble (état)

Les fichiers attendus sont fournis : `docker-compose.yml` (racine, services
`db`, `backend`, `frontend`, + `db-init` bonus), `bibliotheque-backend/Dockerfile`
et `bibliotheque-frontend/Dockerfile`. L'ensemble a été validé **pièce par
pièce** dans l'environnement de travail (image `postgres:16`, build Maven du
backend sur JDK 17/21, build Angular, démarrage du backend, seed automatique,
API fonctionnelle). Le `docker compose up` complet n'a pas pu être mené de bout
en bout ici (accès réseau à Docker Hub instable dans l'environnement) : les
captures demandées seront ajoutées dans `epreuve/captures/` dès qu'il tourne
sur une machine au réseau nominal.

---

## Partie 4 — Suivre une donnée

### 4.1 Trajet de l'**emprunt d'un livre** (du clic à la base)

| # | Couche | Fichier (chemin exact) | Ce qui s'y passe |
|---|---|---|---|
| 1 | Navigateur | `bibliotheque-frontend/src/app/borrow-book/borrow-book.component.html` | La liste des livres est affichée ; clic sur le bouton **Borrow** d'un livre → `borrowBook(book.bookId)` |
| 2 | Navigateur | `bibliotheque-frontend/src/app/borrow-book/borrow-book.component.ts` | `borrowBook()` construit l'objet `Borrow` (`bookId` = cliqué, `userId` = id de l'utilisateur connecté) et appelle `borrowService.borrowBook(this.borrow)` |
| 3 | Navigateur | `bibliotheque-frontend/src/app/_service/borrow.service.ts` | Traduit l'appel en `POST http://localhost:8080/borrow`, objet sérialisé en JSON |
| 4 | Navigateur | `bibliotheque-frontend/src/app/_auth/auth.interceptor.ts` | Ajoute `Authorization: Bearer <token>` à la requête (aucun composant ne l'écrit) |
| 5 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/JwtRequestFilter.java` | Extrait le token, en tire le `username`, recharge l'utilisateur et le place dans le `SecurityContext` |
| 6 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/controller/BorrowController.java` (`borrowBook`) | Charge l'utilisateur et le livre ; si `noOfCopies < 1` → refus ; sinon décrémente le stock, calcule `issueDate` (maintenant) et `dueDate` (**+7 jours** via `Calendar`), puis sauvegarde l'emprunt |
| 7 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/dao/UsersRepository.java`, `BooksRepository.java`, `BorrowRepository.java` | `findById` (×2), puis `save(book)` (mise à jour) et `save(borrow)` (insertion) |
| 8 | Backend | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java` | `borrowBook()` fait `noOfCopies--` ; `Borrow.java` (`@Table(name = "Borrow")`) porte les dates sérialisées en `dd-MM-yyyy` |
| 9 | Base | PostgreSQL | Hibernate émet **deux** requêtes : `UPDATE books SET no_of_copies = … WHERE book_id = …` puis `INSERT INTO borrow (book_id, user_id, issue_date, due_date, …) VALUES (…)` (visibles dans les logs grâce à `spring.jpa.show-sql=true`) |

**Ce que `borrowBook()` fait de particulier** par rapport à la création d'un
livre : il modifie **deux tables** dans la même opération — la table `books`
(décrémentation du stock) **et** la table `borrow` (insertion de l'emprunt avec
calcul des dates) — là où la création d'un livre ne touche qu'une seule table
avec un simple `INSERT`.

### 4.2 Les trois manipulations

| Manipulation | Code / comportement observé | Fichier responsable |
|---|---|---|
| `curl -X POST http://localhost:8080/admin/books` sans en-tête `Authorization` | **HTTP 401** | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/JwtAuthenticationEntryPoint.java` (via `WebSecurityConfiguration`) |
| Se connecter avec un compte de rôle `User`, puis ouvrir `/books` dans le navigateur | **Aucun appel réseau** : le guard redirige immédiatement vers la page *forbidden* | `bibliotheque-frontend/src/app/_auth/auth.guard.ts` (+ `app-routing.module.ts`, `data:{roles:['Admin']}`). C'est **la** manipulation sans requête HTTP : la décision est prise côté client, avant tout appel. (Vérification API : `GET /admin/books` avec un token User répond 200 — l'endpoint exige l'authentification mais pas le rôle Admin ; la protection réelle de l'écran est le guard.) |
| `GET /admin/books/9999` avec un token d'administrateur valide | **HTTP 404**, corps `{"status":404,"message":"Book with id 9999 does not exist."}` | `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/controller/BooksController.java` → `orElseThrow(NotFoundException)` |

### 4.3 La double protection est-elle redondante ?

Non. Le guard (`auth.guard.ts`) n'est qu'une **commodité d'interface** : il
évite d'afficher des écrans auxquels on n'a pas droit et améliore l'expérience.
Il ne protège rien, car il s'exécute dans le navigateur, que l'utilisateur
contrôle (un simple `curl` le contourne). La seule protection qui compte est
**côté serveur** (`JwtRequestFilter` + `@PreAuthorize` + `WebSecurityConfiguration`).
Si l'on devait n'en garder qu'une, ce serait la protection serveur — le guard
front ne peut pas faire foi pour la sécurité.

---

## Bonus

**Défaut documenté (+0,5 pt)** — *Fuite de stack trace dans les réponses
d'erreur*. La réponse `404` de `GET /admin/books/9999` contient un champ `trace`
avec la **pile d'exécution Java complète** (noms de classes internes, chemins
des fichiers, versions des bibliothèques — `tomcat-embed-core-9.0.45.jar`,
`BooksController.java:31`…). Risque : **divulgation d'informations** exploitable
par un attaquant pour cartographier l'application (framework, versions,
structure du code). Correction : désactiver le détail dans
`application.properties` (`server.error.include-stacktrace=never`) et/ou
centraliser la gestion d'erreurs dans un `@ControllerAdvice` qui renvoie un
corps d'erreur propre (code + message) sans trace.

**Autres bonus** : service `db-init` dans `docker-compose.yml` (+1 pt —
insère admin/admin123 et trois livres au premier démarrage, idempotent),
README « Démarrage rapide en 3 commandes » en tête du README (+0,5 pt).
