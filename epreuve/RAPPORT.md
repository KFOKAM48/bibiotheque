# Épreuve — Séance 1

**Nom** : Clément Kengne  
**Branche** : `seance1-clement`  
**Date** : 26 août 2026

---

## Partie 1 — L'environnement

### 1.1 Versions installées

```
java -version
openjdk version "25.0.2" 2026-01-20

node -v
v22.16.0

npm -v
10.9.2

docker compose version
Docker Compose version v2.29.1

git --version
git version 2.34.1
```

### 1.2 Version Java Maven vs système

`mvn -version` affiche Java 25 (le même que `java -version`). C'est la variable `JAVA_HOME` qui détermine le JDK utilisé par Maven. Si plusieurs JDK sont installés, Maven suit `JAVA_HOME`, pas la commande `java` dans le PATH.

### 1.3 Build avec `./mvnw clean package`

Le build original échoue car le `pom.xml` original ciblait Spring Boot 2.4.5 avec Java 1.8. Le projet a été **modernisé** pour Spring Boot 4.0.0-M1 avec Java 17+.

**Deux stratégies possibles :**
1. **Moderniser le projet** (choisi) : Upgrader Spring Boot, Java, et les dépendances. Avantage : projet maintenable. Inconvénient : modifications du pom.xml.
2. **Utiliser un JDK plus ancien** : Installer JDK 8/11. Avantage : aucun changement de code. Inconvénient : JDK obsolète, pas de maintenance.

---

## Partie 2 — Arborescence

### 2.1 URL de la base de données

**Fichier** : `bibliotheque-backend/src/main/resources/application.properties`

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/bibliotheque?createDatabaseIfNotExist=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=mysql
```

### 2.2 URL accessible sans authentification

**Fichier** : `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java`

```java
.requestMatchers("/authenticate", "/register", "/borrow/**", "/admin/books", "/admin/books/**", "/error", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
```

### 2.3 Entité Books → Table MySQL

**Classe** : `bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/entity/Books.java`

```java
@Entity
@Table(name = "Books")
public class Books { ... }
```

La table vise `Books` (avec B majuscule). Hibernate génère le SQL via les annotations `@Entity` et `@Table`.

### 2.4 BooksRepository — code généré

`BooksRepository` est une interface vide étendant `JpaRepository<Books, Integer>`. Spring Data JPA génère l'implémentation au **démarrage de l'application** (pas à la compilation). Le code de `save()` est écrit par Spring Data automatiquement.

### 2.5 Frontend — URL backend en dur

Les trois services contiennent `http://localhost:8080` (corrigé en `8082`) :

1. `_service/books.service.ts` : `private baseURL = "http://localhost:8080/admin/books"`
2. `_service/users.service.ts` : `private baseURL = "http://localhost:8080/admin/users"` + `"http://localhost:8080/authenticate"`
3. `_service/borrow.service.ts` : `private baseURL = "http://localhost:8080/borrow"`

**Problème** : Le code s'exécute dans le **navigateur** (pas dans le conteneur). `localhost` désigne la machine de l'utilisateur, pas le serveur. En déploiement, il faut une URL relative ou une variable d'environnement.

### 2.6 Routes protégées

**Fichier** : `bibliotheque-frontend/src/app/app-routing.module.ts`

| Route | Rôle | Protégée ? |
|-------|------|------------|
| `/books` | Admin | ✅ `canActivate: [AuthGuard], data: {roles: ['Admin']}` |
| `/create-book` | Admin | ✅ |
| `/update-book/:bookId` | Admin | ✅ |
| `/book-details/:bookId` | Admin | ✅ |
| `/users` | Admin | ✅ |
| `/register-user` | Admin | ✅ |
| `/user-details/:userId` | Admin | ✅ |
| `/update-user/:userId` | Admin | ✅ |
| `/borrow-book` | User | ✅ `data: {roles: ['User']}` |
| `/return-book` | User | ✅ |
| `/` (home) | Public | ❌ Normal : page d'accueil |
| `/login` | Public | ❌ Normal : formulaire de login |
| `/forbidden` | Public | ❌ Normal : page d'erreur |

---

## Partie 4 — Trajet d'une donnée

### 4.1 Emprunt d'un livre — Trajet complet

| # | Couche | Fichier | Ce qui s'y passe |
|---|--------|---------|------------------|
| 1 | Navigateur | `borrow-book.component.html` | Clic sur "Borrow" → `borrowBook(book.bookId)` |
| 2 | Navigateur | `borrow-book.component.ts` | `borrowBook()` appelle `borrowService.borrowBook(this.borrow)` |
| 3 | Navigateur | `_service/borrow.service.ts` | `POST http://localhost:8082/borrow` avec `{bookId, userId}` |
| 4 | Navigateur | `_auth/auth.interceptor.ts` | Ajoute `Authorization: Bearer <token>` au header |
| 5 | Backend | `JwtRequestFilter.java` | Extrait le token, charge l'utilisateur, le pose dans SecurityContext |
| 6 | Backend | `WebSecurityConfiguration.java` | Vérifie que `/borrow/**` est dans `permitAll()` |
| 7 | Backend | `BorrowController.java` | `@PostMapping` reçoit le `Borrow`, appelle `borrowBook()` |
| 8 | Backend | `BorrowRepository.java` | `findById(bookId)` → charge le livre, `save(book)` → met à jour `noOfCopies` |
| 9 | Backend | `UsersRepository.java` | `findById(userId)` → charge l'utilisateur |
| 10 | Backend | `Books.java` | `borrowBook()` → décrémente `noOfCopies` |
| 11 | Backend | `Borrow.java` | Nouvel emprunt avec `issueDate`, `dueDate` (+7 jours) |
| 12 | Base | MySQL | `UPDATE books SET no_of_copies = ...` + `INSERT INTO borrow ...` |
| 13 | Retour | `borrow-book.component.ts` | `subscribe()` reçoit le message, rafraîchit la liste |

**Particularité** : `BorrowController.borrowBook()` touche **deux tables** : `books` (UPDATE noOfCopies) et `borrow` (INSERT).

### 4.2 Manipulations de test

| Manipulation | Code / Comportement | Fichier responsable |
|---|---|---|
| `POST /admin/books` sans token | **401 Unauthorized** | `JwtAuthenticationEntryPoint.java` |
| User va sur `/books` | **Page Forbidden** (front) | `auth.guard.ts` + `@PreAuthorize` back |
| `GET /admin/books/9999` avec token Admin | **404 Not Found** | `NotFoundException` + `BooksController` |

### 4.3 Double protection (front + back)

La protection est **redondante mais nécessaire**. Le guard côté navigateur (`auth.guard.ts`) empêche l'affichage de la page, mais un appel curl ou Postman contourne Angular. Seul `@PreAuthorize` côté serveur garantit la sécurité. Si l'on devait n'en garder qu'une, c'est **`@PreAuthorize`** — la seule qui protège réellement les données.

---

## Partie 5 — Git

- Branche : `seance1-clement` (partant de `main`)
- Commits : messages explicites à l'impératif
- Aucun fichier généré versionné (`node_modules/`, `target/` exclus)
- Pull Request ouverte avec description complète
