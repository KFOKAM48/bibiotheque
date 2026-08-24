# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Nature du dépôt

Dépôt **pédagogique** (SPEC, séance 1) : une application de gestion de bibliothèque
volontairement **datée et incomplète**. Le README (section 2) et `EPREUVE-SEANCE-1.md`
listent explicitement ce qui ne marche pas — build JDK/Lombok, absence de compte
initial, URL d'API en dur dans le front, etc. **Ces défauts sont les exercices, pas
des bugs à corriger spontanément.** Ne « réparez » un point de cette liste que si on
le demande explicitement ; sinon, signalez-le et laissez-le en place.

`README.md`, `SEANCE-1.md` et `EPREUVE-SEANCE-1.md` sont le support de cours : si un
changement de code invalide ce qu'ils décrivent (ports, URLs, identifiants, trajet
d'une donnée), il faut les mettre à jour en même temps.

## Structure

Un dépôt Git, deux applications indépendantes + un `docker-compose.yml` à la racine :

- `bibliotheque-backend/` — Spring Boot 2.4.5, API REST, port **8080**
- `bibliotheque-frontend/` — Angular 14, port **4200**
- racine — `docker-compose.yml` (Postgres 15 + backend)

## Commandes

Backend (`cd bibliotheque-backend`) :

```bash
./mvnw spring-boot:run                      # lancer l'API sur :8080
./mvnw clean package                        # build (jar dans target/)
./mvnw test                                 # tous les tests
./mvnw test -Dtest=BibliothequeApplicationTests           # une classe
./mvnw test -Dtest=MaClasse#maMethode                     # une seule méthode
```

Frontend (`cd bibliotheque-frontend`) :

```bash
npm install
npm start                                   # ng serve sur :4200
npm run build
npm test                                    # Karma + Jasmine (navigateur Chrome)
npx ng test --include='**/books.service.spec.ts'          # un seul fichier de test
```

Pile complète (racine) :

```bash
docker compose up --build                   # Postgres + backend
docker compose down -v                      # + suppression du volume de données
```

Le frontend n'est **pas** dans le compose : il se lance à part avec `npm start`.

## Architecture backend

Découpage strict par responsabilité sous `com.ibizabroker.bibliotheque` :
`controller` (HTTP) → `service` (décision) → `dao` (Spring Data JPA) → `entity`
(tables). Les repositories sont des interfaces vides ou quasi vides : Spring Data
génère l'implémentation au démarrage.

**Chaîne d'authentification JWT** — c'est le point qui demande de lire plusieurs
fichiers à la fois :

1. `JwtController` expose `POST /authenticate` (ouvert à tous).
2. `JwtService` (qui est aussi le `UserDetailsService`) authentifie via
   l'`AuthenticationManager`, puis `JwtUtil.generateToken` émet un HS512 valable 5 h.
   Le secret est **en dur** dans `JwtUtil.SECRET_KEY`.
3. `JwtRequestFilter` (`OncePerRequestFilter`, placé avant
   `UsernamePasswordAuthenticationFilter`) lit `Authorization: Bearer …`, recharge
   l'utilisateur et alimente le `SecurityContext`.
4. `WebSecurityConfiguration` (session `STATELESS`, CSRF désactivé) déclare les
   routes ouvertes : `/authenticate`, `/borrow/**` et `/admin/books/`. Tout le reste
   exige un token ; `JwtAuthenticationEntryPoint` renvoie 401.
5. Les autorisations fines passent par `@PreAuthorize("hasRole('Admin')")` sur les
   méthodes de contrôleur (403 sinon).

**Rôles** : `JwtService.getAuthority` préfixe le `roleName` par `ROLE_`. Les valeurs
en base sont donc `Admin` et `User` (sensibles à la casse) — pas `ROLE_ADMIN`.

**CORS** : configuré à deux endroits qui se recouvrent — `CorsConfiguration`
(global, tous patterns d'origine) et des `@CrossOrigin("http://localhost:4200/")`
sur `AdminController` / `BooksController`. Toucher à l'un sans l'autre casse le front.

**Logique métier** : elle vit dans `BorrowController` et dans l'entité `Books`
(`borrowBook()` / `returnBook()` décrémentent/incrémentent `noOfCopies`). Un emprunt
écrit dans **deux** tables (`Borrow` + `Books`) sans transaction explicite ; l'échéance
est fixée à J+7. Il n'y a pas de couche service côté métier — c'est assumé dans le cours.

**Schéma** : `spring.jpa.hibernate.ddl-auto=update`, donc Hibernate crée les tables
mais jamais la base. `Users` et `Books` utilisent `GenerationType.AUTO` (table
`hibernate_sequence` partagée), `Role` et `Borrow` utilisent `IDENTITY`. Toute insertion
manuelle d'ids doit faire avancer `hibernate_sequence`, sinon collision au prochain
`save()`.

**Amorçage** : aucun utilisateur en base et `POST /admin/users` chiffre le mot de passe
en BCrypt. Le premier admin s'insère en SQL après le premier démarrage (procédure
complète dans README section 5, compte `admin` / `admin123`).

## État en cours : migration MySQL → PostgreSQL

Non commité au moment de l'écriture. À connaître avant de toucher à la config :

- `pom.xml` : `mysql-connector-java` remplacé par `org.postgresql:postgresql`.
- `application.properties` : URL locale passée en `jdbc:postgre://localhost:5432/…`
  (préfixe JDBC invalide, le pilote attend `jdbc:postgresql://`) et le dialecte est
  resté `MySQL5InnoDBDialect`.
- `docker-compose.yml` neutralise ces deux points via `SPRING_DATASOURCE_URL` et
  `SPRING_JPA_PROPERTIES_HIBERNATE_DIALECT` : **le backend démarre en Docker mais pas
  en local** avec le fichier tel quel.
- `Dockerfile` : build multi-étages sur `eclipse-temurin:17`, alors que `pom.xml` cible
  `java.version=1.8` (d'où l'erreur Lombok `JCTree$JCImport` sur les JDK récents —
  point traité en séance).
- Le README décrit encore MySQL (port 3306, `root`/`mysql`) : à réaligner si la
  migration est validée.

## Frontend (repères utiles depuis le backend)

Un dossier par écran, tous les appels réseau dans `src/app/_service/` avec l'URL
`http://localhost:8080` **écrite en dur** (pas dans `environment.ts`).
`_auth/auth.interceptor.ts` ajoute le `Bearer` sur chaque requête et redirige vers
`/login` sur 401, `/forbidden` sur 403 ; `_auth/auth.guard.ts` filtre les routes par
rôle. Un changement de contrat d'API se répercute dans `_service/` et `_model/`.

## Git

Conventions imposées par le cours (README section 8) : jamais de commit direct sur
`main`, une branche par sujet (`feat/…`, `epreuve/nom-prenom`), messages en français
à l'impératif avec préfixe conventionnel (`feat:`, `refactor:`, `docs:`), `git add`
ciblé plutôt que `git add .`. `target/`, `node_modules/` et `dist/` ne se commitent
jamais.
