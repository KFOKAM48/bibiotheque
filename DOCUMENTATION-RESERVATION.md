# Module Réservation — Documentation Technique

## Table des matières

1. [Vue d'ensemble](#1-vue-densemble)
2. [Infrastructure : Docker + PostgreSQL](#2-infrastructure--docker--postgresql)
3. [Les fichiers créés](#3-les-fichiers-créés)
4. [L'entité Reservation](#4-lentité-reservation)
5. [Le Repository](#5-le-repository)
6. [Les DTOs](#6-les-dtos)
7. [L'exception ConflictException](#7-lexception-conflictexception)
8. [Le Service — cœur de la logique métier](#8-le-service--cœur-de-la-logique-métier)
9. [Le Contrôleur](#9-le-contrôleur)
10. [La sécurité (WebSecurityConfiguration)](#10-la-sécurité-websecurityconfiguration)
11. [Les tests unitaires](#11-les-tests-unitaires)
12. [Comment tester dans Swagger](#12-comment-tester-dans-swagger)
13. [Le flux complet d'une réservation](#13-le-flux-complet-dune-réservation)

---

## 1. Vue d'ensemble

Le module Réservation ajoute **8 fichiers** au projet et en modifie **2** :

```
bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/
├── entity/
│   ├── Reservation.java              ← NOUVEAU : l'entité JPA
│   └── ReservationStatus.java        ← NOUVEAU : l'énumération des statuts
├── dao/
│   └── ReservationRepository.java    ← NOUVEAU : accès à la base
├── dto/
│   ├── CreateReservationRequest.java ← NOUVEAU : ce que le client envoie
│   └── ReservationResponse.java      ← NOUVEAU : ce que le serveur renvoie
├── exceptions/
│   └── ConflictException.java        ← NOUVEAU : erreurs métier (409)
├── service/
│   └── ReservationService.java       ← NOUVEAU : toute la logique métier
├── controller/
│   └── ReservationController.java    ← NOUVEAU : les 5 endpoints
└── configuration/
    └── WebSecurityConfiguration.java ← MODIFIÉ : autorise /api/reservations/**

bibliotheque/
├── docker-compose.yml                ← MODIFIÉ : MySQL → PostgreSQL
├── init.sql                          ← MODIFIÉ : syntaxe PostgreSQL
└── DOCUMENTATION-RESERVATION.md      ← NOUVEAU : ce fichier
```

**Pourquoi cette séparation ?** C'est le même schéma que le reste du projet :
- **Controller** = reçoit la requête HTTP, délègue au service, renvoie la réponse
- **Service** = contient TOUTE la logique métier (règles de gestion)
- **Repository** = parle à la base de données (Spring Data génère le code SQL)
- **Entity** = représente une ligne de table PostgreSQL
- **DTO** = objets de transfert, jamais l'entité brute ne sort du service

---

## 2. Infrastructure : Docker + PostgreSQL

### docker-compose.yml

Le projet utilise **PostgreSQL 16** (plus MySQL). Le `docker-compose.yml` définit 3 services :

```yaml
services:
  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_USER: root
      POSTGRES_PASSWORD: postgres
      POSTGRES_DB: bibliotheque          # ← crée la base auto
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data  # ← persiste les données
      - ./init.sql:/docker-entrypoint-initdb.d/init.sql  # ← exécute le SQL auto
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U root -d bibliotheque"]
      interval: 5s
      timeout: 5s
      retries: 10

  backend:
    build:
      context: ./bibliotheque-backend
      dockerfile: Dockerfile
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/bibliotheque
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: postgres
      SPRING_JPA_HIBERNATE_DDL_AUTO: update
    depends_on:
      postgres:
        condition: service_healthy     # ← attend que PG soit prêt
    restart: on-failure

  frontend:
    build:
      context: ./bibliotheque-frontend
      dockerfile: Dockerfile
    ports:
      - "4200:80"
```

### Le flow de démarrage automatique

```
docker compose up --build
         │
         ▼
┌─────────────────────────────────────┐
│ 1. PostgreSQL démarre               │
│    POSTGRES_DB=bibliotheque         │
│    → crée la base automatiquement  │
└─────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────┐
│ 2. PostgreSQL exécute init.sql      │
│    /docker-entrypoint-initdb.d/     │
│    → crée rôles + compte admin      │
└─────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────┐
│ 3. Healthcheck : pg_isready        │
│    → attend que PG soit opérationnel│
└─────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────┐
│ 4. Backend démarre                  │
│    Hibernate crée les tables auto   │
│    (ddl-auto=update)                │
└─────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────┐
│ 5. Frontend se build avec Angular   │
│    → sert sur le port 4200          │
└─────────────────────────────────────┘
```

### Connexion à la base PostgreSQL

| Paramètre | Valeur (Docker) | Valeur (local) |
|---|---|---|
| Host | `postgres` (nom service) | `localhost` |
| Port | `5432` | `5432` |
| Database | `bibliotheque` | `bibliotheque` |
| User | `root` | `root` |
| Password | `postgres` | `postgres` |

---

## 3. Les fichiers créés

| Fichier | Rôle | Taille |
|---|---|---|
| `ReservationStatus.java` | Enum des 5 statuts possibles | 8 lignes |
| `Reservation.java` | Entité JPA = table `reservation` en PostgreSQL | ~35 lignes |
| `ReservationRepository.java` | Interface Spring Data avec 6 requêtes custom | ~18 lignes |
| `CreateReservationRequest.java` | DTO d'entrée (livreId + adherentId) | ~10 lignes |
| `ReservationResponse.java` | DTO de sortie (tout sauf les objets JPA) | ~18 lignes |
| `ConflictException.java` | Exception 409 pour les règles métier | ~15 lignes |
| `ReservationService.java` | Logique métier complète (RG-01 à RG-06) | ~200 lignes |
| `ReservationController.java` | 5 endpoints REST | ~60 lignes |

---

## 4. L'entité Reservation

**Fichier :** `entity/Reservation.java`

```java
@Data
@Entity
@Table(name = "Reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "book_id", nullable = false)
    private Books livre;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "adherent_id", nullable = false)
    private Users adherent;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    private Date dateReservation;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    private Date dateExpiration;

    @Enumerated(EnumType.STRING)
    private ReservationStatus statut;
}
```

### Annotations expliquées

| Annotation | Ce qu'elle fait |
|---|---|
| `@Data` (Lombok) | Génère getters, setters, toString, equals, hashCode |
| `@Entity` | Cette classe = une table PostgreSQL. Hibernate la crée automatiquement. |
| `@Table(name = "Reservation")` | Nom exact de la table |
| `@Id` + `@GeneratedValue(IDENTITY)` | Clé primaire auto-incrémentée (PostgreSQL gère nativement) |
| `@ManyToOne` | Une réservation = un livre + un adhérent |
| `@JoinColumn` | Nom de la colonne FK dans la table |
| `@JsonSerialize(using = JsonDataSerializer.class)` | Dates formatées en `dd-MM-yyyy` |
| `@Enumerated(EnumType.STRING)` | Statut stocké comme texte (`"EN_ATTENTE"`) |

### Ce que Hibernate crée en base

```sql
CREATE TABLE reservation (
    id SERIAL PRIMARY KEY,
    book_id INT NOT NULL REFERENCES books(book_id),
    adherent_id INT NOT NULL REFERENCES users(user_id),
    date_reservation TIMESTAMP,
    date_expiration TIMESTAMP,
    statut VARCHAR(255)
);
```

### L'énumération ReservationStatus

**Fichier :** `entity/ReservationStatus.java`

```java
public enum ReservationStatus {
    EN_ATTENTE,    // Réservation créée, livre pas encore revenu
    DISPONIBLE,    // Le livre est revenu, l'adhérent peut le récupérer
    ANNULEE,       // L'adhérent a annulé
    EXPIREE,       // La dateExpiration est dépassée
    HONOREE        // L'adhérent a récupéré le livre
}
```

**Les statuts "actifs"** (qui comptent pour la limite de 3) : `EN_ATTENTE` et `DISPONIBLE`.

---

## 5. Le Repository

**Fichier :** `dao/ReservationRepository.java`

```java
@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    List<Reservation> findByStatut(ReservationStatus statut);
    List<Reservation> findByAdherentUserId(Integer adherentId);
    List<Reservation> findByAdherentUserIdAndStatut(Integer adherentId, ReservationStatus statut);
    List<Reservation> findByLivreBookId(Integer bookId);
    List<Reservation> findByAdherentUserIdAndLivreBookIdAndStatutIn(Integer adherentId, Integer bookId, List<ReservationStatus> statuts);
    long countByAdherentUserIdAndStatutIn(Integer adherentId, List<ReservationStatus> statuts);
}
```

### Comment Spring Data génère le SQL

| Méthode | SQL généré | Utilisé par |
|---|---|---|
| `findByStatut(s)` | `SELECT * FROM reservation WHERE statut = ?` | `findAll(statut, null)` |
| `findByAdherentUserId(id)` | `SELECT * FROM reservation WHERE adherent_id = ?` | `findAll(null, adherentId)` |
| `findByAdherentUserIdAndStatut(a, s)` | `SELECT ... WHERE adherent_id = ? AND statut = ?` | `findAll(statut, adherentId)` |
| `findByAdherentUserIdAndLivreBookIdAndStatutIn(...)` | `SELECT ... WHERE adherent_id = ? AND book_id = ? AND statut IN (?, ?)` | **RG-02** |
| `countByAdherentUserIdAndStatutIn(a, list)` | `SELECT COUNT(*) ... WHERE adherent_id = ? AND statut IN (?, ?)` | **RG-03** |

---

## 6. Les DTOs

### CreateReservationRequest (entrée)

```java
@Data
public class CreateReservationRequest {
    private Integer livreId;
    private Integer adherentId;
}
```

**Pourquoi un DTO d'entrée ?** Le client n'envoie que 2 champs. Le DTO **contraint** ce que le client peut envoyer et empêche de falsifier le statut ou les dates.

### ReservationResponse (sortie)

```java
@Data
public class ReservationResponse {
    private Integer id;
    private Integer livreId;
    private String livreNom;
    private Integer adherentId;
    private String adherentNom;
    private Date dateReservation;
    private Date dateExpiration;
    private ReservationStatus statut;
}
```

**Pourquoi un DTO de sortie ?** L'entité `Reservation` contient des objets `Books` et `Users` complets (avec le mot de passe hashé !). Le DTO **sécurise** la sortie.

### La conversion toResponse()

```java
private ReservationResponse toResponse(Reservation reservation) {
    ReservationResponse response = new ReservationResponse();
    response.setId(reservation.getId());
    response.setLivreId(reservation.getLivre().getBookId());
    response.setLivreNom(reservation.getLivre().getBookName());
    response.setAdherentId(reservation.getAdherent().getUserId());
    response.setAdherentNom(reservation.getAdherent().getName());
    response.setDateReservation(reservation.getDateReservation());
    response.setDateExpiration(reservation.getDateExpiration());
    response.setStatut(reservation.getStatut());
    return response;
}
```

---

## 7. L'exception ConflictException

**Fichier :** `exceptions/ConflictException.java`

```java
@ResponseStatus(value = HttpStatus.CONFLICT)
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
```

Quand on fait `throw new ConflictException("RG-03 : ...")`, Spring renvoie :

```json
{
    "status": 409,
    "error": "Conflict",
    "message": "RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.",
    "path": "/api/reservations"
}
```

---

## 8. Le Service — cœur de la logique métier

**Fichier :** `service/ReservationService.java`

### La création : create()

Flux complet, étape par étape :

```
POST /api/reservations { "livreId": 1, "adherentId": 3 }
         │
         ▼
┌─────────────────────────────────┐
│ 1. Validation des champs       │
│    livreId null ? → 400         │
│    adherentId null ? → 400      │
└─────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│ 2. Charger le livre en base    │
│    Introuvable ? → 404         │
└─────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│ 3. Charger l'adhérent en base  │
│    Introuvable ? → 404         │
└─────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│ 4. RG-01 : Livre indisponible? │
│    noOfCopies > 0 ? → 409      │
└─────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│ 5. RG-02 : Déjà réservé sur    │
│    ce livre ? → 409             │
└─────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│ 6. RG-03 : Déjà 3 réservations │
│    actives ? → 409              │
└─────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│ 7. Créer Reservation           │
│    - dateReservation = maint.  │
│    - dateExpiration = +7 jours │
│    - statut = EN_ATTENTE        │
└─────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────┐
│ 8. Sauvegarder + convertir DTO │
└─────────────────────────────────┘
```

### Les règles de gestion implémentées

| Réf. | Règle | Où dans le code |
|---|---|---|
| **RG-01** | On ne peut réserver qu'un livre indisponible | `if (livre.getNoOfCopies() > 0) → ConflictException("RG-01")` |
| **RG-02** | Un adhérent ne peut avoir qu'une seule réservation active sur un même livre | `findByAdherentUserIdAndLivreBookIdAndStatutIn(...) → ConflictException("RG-02")` |
| **RG-03** | Un adhérent ne peut pas dépasser 3 réservations actives | `countByAdherentUserIdAndStatutIn(...) >= 3 → ConflictException("RG-03")` |
| **RG-04** | dateExpiration = dateReservation + 7 jours | `Calendar.add(Calendar.DATE, 7)` côté serveur |
| **RG-05** | Annulation uniquement si EN_ATTENTE ou DISPONIBLE | `if (statut != EN_ATTENTE && statut != DISPONIBLE) → ConflictException("RG-05")` |
| **RG-06** | ANNULEE, EXPIREE, HONOREE ne peuvent plus changer | `if (statut == ANNULEE \|\| EXPIREE \|\| HONOREE) → ConflictException("RG-06")` |

### L'annulation : annuler()

```java
public ReservationResponse annuler(Integer id) {
    Reservation reservation = reservationRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " introuvable."));

    // RG-06 vérifié en premier
    if (reservation.getStatut() == ReservationStatus.ANNULEE
            || reservation.getStatut() == ReservationStatus.EXPIREE
            || reservation.getStatut() == ReservationStatus.HONOREE) {
        throw new ConflictException("RG-06 : ...");
    }

    // RG-05
    if (reservation.getStatut() != ReservationStatus.EN_ATTENTE
            && reservation.getStatut() != ReservationStatus.DISPONIBLE) {
        throw new ConflictException("RG-05 : ...");
    }

    reservation.setStatut(ReservationStatus.ANNULEE);
    return toResponse(reservationRepository.save(reservation));
}
```

### Le listage : findAll()

```java
public List<ReservationResponse> findAll(ReservationStatus statut, Integer adherentId) {
    if (statut != null && adherentId != null) → findByAdherentUserIdAndStatut
    else if (statut != null)                 → findByStatut
    else if (adherentId != null)             → findByAdherentUserId
    else                                     → findAll
}
```

Permet des combinaisons :
- `GET /api/reservations` → tout
- `GET /api/reservations?statut=EN_ATTENTE` → par statut
- `GET /api/reservations?adherentId=3` → par adhérent
- `GET /api/reservations?statut=DISPONIBLE&adherentId=3` → les deux

---

## 9. Le Contrôleur

**Fichier :** `controller/ReservationController.java`

Le contrôleur est **mince** : zéro logique métier, juste HTTP.

### Les 5 endpoints

| Verbe | Chemin | Rôle | Succès | Erreurs |
|---|---|---|---|---|
| `POST` | `/api/reservations` | — | 201 + body DTO | 400, 404, 409 |
| `GET` | `/api/reservations` | — | 200 + liste DTO | — |
| `GET` | `/api/reservations/{id}` | — | 200 + body DTO | 404 |
| `PATCH` | `/api/reservations/{id}/annuler` | — | 200 + body DTO | 404, 409 |
| `DELETE` | `/api/reservations/{id}` | — | 200 + message confirmation | 404 |

### DELETE — réponse de confirmation

```java
@DeleteMapping("/{id}")
public ResponseEntity<Map<String, Object>> delete(@PathVariable Integer id) {
    reservationService.delete(id);
    Map<String, Object> response = new HashMap<>();
    response.put("message", "Réservation avec l'id " + id + " supprimée avec succès.");
    response.put("deleted", Boolean.TRUE);
    return ResponseEntity.ok(response);
}
```

Réponse :

```json
{
    "message": "Réservation avec l'id 5 supprimée avec succès.",
    "deleted": true
}
```

### Les annotations clés

| Annotation | Signification |
|---|---|
| `@RestController` | Renvoie du JSON, pas des vues HTML |
| `@RequestMapping("/api/reservations")` | Toutes les routes commencent par `/api/reservations` |
| `@PostMapping` | POST pour créer |
| `@RequestBody` | Corps JSON converti en DTO |
| `@RequestParam(required = false)` | Paramètre de query string optionnel |
| `@PathVariable` | Valeur extraite de l'URL `{id}` |
| `@PatchMapping("/{id}/annuler")` | PATCH car modification partielle |
| `ResponseEntity.status(CREATED)` | Code HTTP 201 |
| `ResponseEntity.ok(response)` | Code HTTP 200 avec body |

---

## 10. La sécurité (WebSecurityConfiguration)

**Fichier modifié :** `configuration/WebSecurityConfiguration.java`

```java
.antMatchers("/authenticate", "/borrow/**", "/admin/books/**",
             "/api/reservations/**",          // ← AJOUTÉ
             "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
             "/swagger-resources/**", "/webjars/**").permitAll()
```

`/api/reservations/**` est dans `permitAll()` : pas besoin de token pour réserver.

---

## 11. Les tests unitaires

**Fichier :** `test/.../ReservationServiceRG03Test.java`

### Principe

On teste le `ReservationService` **sans base de données** avec Mockito.

```java
@ExtendWith(MockitoExtension.class)
class ReservationServiceRG03Test {
    @Mock
    private ReservationRepository reservationRepository;  // simulé
    @Mock
    private BooksRepository booksRepository;               // simulé
    @Mock
    private UsersRepository usersRepository;               // simulé
    @InjectMocks
    private ReservationService reservationService;         // testé
```

### Les 6 tests

| # | Test | Scénario | Résultat |
|---|---|---|---|
| 1 | `shouldAllowReservation_whenAdherentHas2ActiveReservations` | 2 actives → crée la 3e | ✅ Save appelé |
| 2 | `shouldAllowReservation_whenAdherentHas3ActiveReservationsButDifferentBook` | 2 actives → frontière | ✅ Save appelé |
| 3 | `shouldRejectReservation_whenAdherentAlreadyHas3ActiveReservations` | 3 actives → 4e refusée | ❌ ConflictException RG-03 |
| 4 | `shouldRejectReservation_whenAdherentHasMoreThan3ActiveReservations` | 5 actives | ❌ ConflictException RG-03 |
| 5 | `shouldAllowReservation_whenAdherentHas0ActiveReservations` | Première résa | ✅ Save appelé |
| 6 | `shouldCountOnlyActiveStatuses_notCancelledOrExpired` | 4 total, 2 actives | ✅ Seuls EN_ATTENTE+DISPONIBLE comptent |

---

## 12. Comment tester dans Swagger

### Étape 1 — Ouvre Swagger

**`http://localhost:8080/swagger-ui.html`**

### Étape 2 — Authentifie-toi

1. Va sur **`POST /authenticate`** → Try it out
2. Body :
   ```json
   {
     "username": "admin",
     "password": "admin123"
   }
   ```
3. Execute → copie le `jwtToken`
4. Clique **🔒 Authorize** en haut → colle le token → **Authorize** → **Close**

### Étape 3 — Liste les livres

**`GET /admin/books`** → Try it out → Execute

Note les **bookId** des livres avec `noOfCopies: 0` (réservables).

### Étape 4 — Crée une réservation

**`POST /api/reservations`** → Try it out → Body :

```json
{
  "livreId": 1,
  "adherentId": 3
}
```

> ⚠️ **RG-01** : on ne peut réserver qu'un livre **indisponible** (0 copies)

### Étape 5 — Affiche par ID

**`GET /api/reservations/{id}`** → mets l'ID renvoyé à l'étape 4 (ex: `5`)

### Étape 6 — Liste toutes les réservations

**`GET /api/reservations`** → Execute

### Étape 7 — Annule une réservation

**`PATCH /api/reservations/{id}/annuler`** → mets l'ID

### Étape 8 — Supprime une réservation

**`DELETE /api/reservations/{id}`** → mets l'ID

Réponse :
```json
{
  "message": "Réservation avec l'id 5 supprimée avec succès.",
  "deleted": true
}
```

### Livres réservables

| livreId | Titre | Copies |
|---|---|---|
| 1 | Le Petit Prince | 0 ✅ |
| 3 | Les Misérables | 0 ✅ |
| 5 | 1984 | 0 ✅ |

### Comptes disponibles

| Username | Mot de passe | Rôle | ID |
|---|---|---|---|
| `admin` | `admin123` | Admin | 1 |
| `marie` | `user123` | User | 2 |
| `desta` | `user123` | User | 3 |

---

## 13. Le flux complet d'une réservation

Du clic dans le navigateur jusqu'à la base PostgreSQL :

| # | Couche | Ce qui se passe |
|---|---|---|
| 1 | **Navigateur** | L'utilisateur clique "Réserver" → `POST /api/reservations` |
| 2 | **auth.interceptor.ts** | Ajoute `Authorization: Bearer <token>` |
| 3 | **CorsConfiguration** | Autorise CORS de `localhost:4200` vers `localhost:8080` |
| 4 | **JwtRequestFilter** | Vérifie le token, charge l'utilisateur |
| 5 | **WebSecurityConfiguration** | `/api/reservations/**` dans `permitAll()` → passe |
| 6 | **ReservationController** | `@RequestBody` convertit JSON en `CreateReservationRequest` |
| 7 | **ReservationService** | Vérifie RG-01, RG-02, RG-03 |
| 8 | **ReservationRepository** | `save()` → Hibernate génère `INSERT INTO reservation` |
| 9 | **PostgreSQL** | La ligne est insérée |
| 10 | **Retour** | Converti en `ReservationResponse` (DTO), renvoyé en JSON avec 201 |

### Le diagramme de statut

```
                    ┌──────────────┐
                    │  EN_ATTENTE  │ ← statut initial
                    └──────┬───────┘
                           │
              Le livre revient│(retour d'un emprunt)
                           │
                           ▼
                    ┌──────────────┐
                    │  DISPONIBLE  │ ← l'adhérent peut récupérer
                    └──────┬───────┘
                           │
            ┌──────────────┼──────────────┐
            │              │              │
            ▼              ▼              ▼
     ┌──────────┐  ┌──────────┐  ┌──────────┐
     │ ANNULÉE  │  │ EXPIRÉE  │  │ HONORÉE  │
     └──────────┘  └──────────┘  └──────────┘
     (par adhérent) (date dépassée) (livre récupéré)

     Ces 3 statuts sont FINAUX (RG-06).
```

### Les codes HTTP retournés

| Code | Signification | Quand |
|---|---|---|
| `201` | Created | Réservation créée avec succès |
| `200` | OK | Consultation, annulation, suppression (avec message) |
| `400` | Bad Request | Champs manquants (livreId ou adherentId null) |
| `404` | Not Found | ID inconnu (livre, utilisateur, ou réservation) |
| `409` | Conflict | Règle de gestion violée (RG-01 à RG-06) |
