# Séance 1 — Remise en route et environnement

## Auteur
- **Nom** : Clément Kengne
- **Batch** : KFOKAM48 — Batch 2 — Phase 3

---

## 1. Cartographie du projet

```
bibiotheque/
├── bibliotheque-backend/          # Backend Spring Boot
│   ├── src/main/java/.../
│   │   ├── entity/                # Entités JPA (Books, Users, Borrow, Role, Reservation)
│   │   ├── dao/                   # Repositories (JpaRepository)
│   │   ├── service/               # Logique métier (JwtService, ReservationService)
│   │   ├── controller/            # Controllers REST (BooksController, BorrowController, etc.)
│   │   ├── configuration/         # Sécurité JWT, CORS, OpenAPI
│   │   ├── exceptions/            # Exceptions personnalisées (404, 409, 400)
│   │   └── util/                  # Utilitaires (JwtUtil)
│   └── src/main/resources/
│       └── application.properties # Configuration (port 8082, MySQL)
├── bibliotheque-frontend/         # Frontend Angular 14
│   └── src/app/
│       ├── _model/                # Modèles TypeScript (Books, Users, Borrow, Role)
│       ├── _service/              # Services HTTP (BooksService, UsersService, BorrowService)
│       ├── _auth/                 # AuthInterceptor + AuthGuard
│       └── [composants]/          # Composants Angular
└── docker-compose.yml             # MySQL 8.0 en Docker
```

## 2. Démarrage

### Backend
```bash
cd bibliotheque-backend
mvn spring-boot:run
# → http://localhost:8082
```

### Frontend
```bash
cd bibliotheque-frontend
ng serve --port 4200
# → http://localhost:4200
```

### Base de données
```bash
docker-compose up -d
# MySQL 8.0 sur port 3306
```

## 3. API Endpoints

| Méthode | URL | Description |
|---------|-----|-------------|
| POST | /authenticate | Login JWT |
| GET/POST/PUT/DELETE | /admin/books/** | CRUD Livres |
| GET/POST/PUT | /admin/users/** | CRUD Utilisateurs |
| GET/POST/PUT | /borrow/** | Emprunts/Retours |
| POST/GET/PATCH/DELETE | /api/reservations/** | Réservations |

## 4. Swagger
- URL : http://localhost:8082/swagger-ui/index.html
- JSON : http://localhost:8082/v3/api-docs

## 5. Identifiants de test
- **Admin** : admin / admin123
