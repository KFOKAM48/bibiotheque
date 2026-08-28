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

Un dépôt Git, deux applications indépendantes + l'orchestration à la racine :

- `bibliotheque-backend/` — Spring Boot 2.7.18, Java 17, API REST, port **8080**
- `bibliotheque-frontend/` — Angular 14, port **4200** (image nginx)
- `db/` — `seed.sql` + `seed.sh`, l'amorçage joué par le service `seed`
- `postman/` — collection Postman versionnée
- racine — `docker-compose.yml` : `postgres-db` (5433), `backend`, `frontend`, `seed`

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
docker compose up --build                   # les quatre services
docker compose ps                           # seed apparaît seulement avec -a (Exited 0)
docker compose logs seed                    # doit finir par « [seed] terminé »
docker compose down                         # arrête, garde les données
docker compose down -v                      # + suppression du volume de données
docker compose run --rm seed                # rejoue l'amorçage (idempotent)
```

Base : `docker exec -it bibliotheque-db psql -U postgres -d bibliotheque`
(`\dt` pour les tables, `\ds` pour les séquences).

Backend hors Docker — `application.properties` pointe sur 5432 alors que le
conteneur publie **5433**, donc il faut surcharger :

```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/bibliotheque \
SPRING_DATASOURCE_PASSWORD=postgrespassword ./mvnw spring-boot:run
```

Frontend hors Docker : Angular 14 refuse Node 20+. Passer en Node 16, ou
utiliser le conteneur, dont le build est figé sur Node 16.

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
   routes ouvertes : `/authenticate`, `/borrow/**`, `/admin/books/` et la
   `SWAGGER_WHITELIST` (`/v3/api-docs/**`, `/swagger-ui/**`). Tout le reste
   exige un token ; `JwtAuthenticationEntryPoint` renvoie 401.
   Piège : `/admin/books/` **avec** slash final est ouvert, `/admin/books`
   sans slash exige un jeton. Même ressource, deux niveaux d'accès.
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

**Amorçage** : le service `seed` du compose insère rôles, compte `admin` /
`admin123` et quatre livres, après avoir attendu qu'Hibernate ait créé les tables
(un script dans `/docker-entrypoint-initdb.d` s'exécuterait trop tôt). Insertions
conditionnelles, donc rejouables. `POST /admin/users` reste inutilisable pour
l'amorçage : il exige un utilisateur déjà authentifié.

**Documentation d'API** : springdoc 1.7.0 (branche 1.x — la 2.x exige Boot 3).
Swagger UI sur `/swagger-ui.html`, spec sur `/v3/api-docs`. `OpenApiConfiguration`
déclare le schéma `bearerAuth`, d'où le bouton « Authorize ».

**Défauts vérifiés à ne pas corriger spontanément** (matière à rapport) :
`POST /admin/users` a son `@PreAuthorize` commenté — un simple `User` authentifié
peut créer un compte **et lui donner le rôle Admin** (escalade confirmée) ;
`cascade = CascadeType.ALL` sur le `@ManyToMany` de `Users` fait échouer en 500
tout envoi de rôle avec un `roleId` existant (`detached entity passed to persist`),
et le contournement sans `roleId` duplique la ligne dans `role` ; `BorrowController`
fait `findById(...).get()` sans `orElseThrow`, d'où un 500 sur un id inexistant ;
`GET /admin/users` renvoie les hachages BCrypt.

## Points de configuration à connaître

- `application.properties` pointe sur `localhost:5432` ; le conteneur publie
  **5433**. Le compose et la commande locale surchargent par variables
  d'environnement — c'est volontaire, ne pas « corriger » le fichier.
- `spring.main.allow-circular-references=true` : les beans jwtRequestFilter →
  jwtService → authenticationManager → webSecurityConfiguration forment un cycle,
  interdit par défaut depuis Boot 2.6.
- `Dockerfile` backend : build multi-étages sur `eclipse-temurin:17`, cohérent
  avec `java.version=17` dans le `pom.xml`. Maven retélécharge ses dépendances à
  chaque changement de code (`COPY . .` avant le `package`) : ~9 min par build.
- `Dockerfile` frontend : compile sur `node:16-alpine`, sert sur `nginx:alpine`.
  nginx écoute sur **4200** et renvoie `index.html` sur les routes inconnues
  (`try_files`), sinon un rechargement sur `/books` donne un 404 nginx.
- Les URL `http://localhost:8080` du front sont **correctes** telles quelles :
  ce code tourne dans le navigateur. Les remplacer par `backend:8080` casse tout
  sans message d'erreur côté serveur.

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
