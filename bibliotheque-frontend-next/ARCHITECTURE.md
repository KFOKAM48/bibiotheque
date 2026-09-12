# Architecture du frontend Next.js

Next.js 15 (App Router) + TypeScript + Tailwind CSS v4 + shadcn/ui (Base UI) +
**@tanstack/react-query** (état serveur) + **zustand** (état local UI) +
react-hook-form + zod (formulaires).

## Principe général

L'application est **organisée par fonctionnalités métier** (`features/`). Le code
générique vit dans `core/`. Les routes dans `app/` sont de **fines coquilles** :
elles ne font qu'exporter le composant « page » de la feature concernée.

```
src/
├── app/                       # Routes — uniquement des re-exports + layouts
│   ├── layout.tsx             # Racine : fonts, Providers (query, thème, toasts)
│   ├── providers.tsx          # QueryClient + ThemeProvider + Toaster + bootstrap auth
│   ├── page.tsx               # Landing publique
│   ├── login/page.tsx
│   └── (dashboard)/           # Zone authentifiée
│       ├── layout.tsx         # Sidebar + garde de session
│       ├── dashboard/page.tsx
│       ├── books/page.tsx     # export { BooksPage as default } ...
│       ├── users/page.tsx
│       ├── borrow/page.tsx
│       └── reservations/page.tsx
├── components/
│   ├── ui/                    # Composants shadcn/ui générés (button, card, table…)
│   └── app/                   # Composants transverses maison (DashboardShell, ThemeToggle)
├── core/                      # Infrastructure, sans dépendance vers features/
│   ├── config/env.ts
│   ├── http/                  # Client axios + intercepteurs + ApiError
│   ├── lib/                   # auth-storage, format (dates backend)
│   └── types/api.ts           # Miroir du contrat JSON du backend
└── features/                  # Une feature = un domaine métier
    ├── auth/                  # Session (store zustand), login
    ├── books/                 # Catalogue + CRUD
    ├── users/                 # Gestion des utilisateurs (admin)
    ├── borrow/                # Emprunts & retours
    ├── reservations/          # Réservations
    └── home/                  # Landing + tableau de bord
```

## Structure d'une feature

Chaque feature suit le même gabarit (au minimum) :

```
features/<domaine>/
├── api.ts          # Appels HTTP typés (via core/http)
├── types.ts        # Types + schémas zod du domaine
├── store.ts        # Store zustand (état local UI : recherche, dialogs…)
├── hooks/
│   └── index.ts    # Hooks React Query (queries + mutations) et hooks métier
├── components/     # Composants UI + composants « page »
└── index.ts        # Baril public de la feature
```

**Règles strictes :**

1. **Aucun appel API ni `useState` dans les composants UI.** Les données viennent
   des hooks React Query, l'état local UI des stores zustand, les formulaires de
   react-hook-form. Les composants ne font qu'afficher et déclencher des actions.
2. **`core/` est autonome** : il n'importe jamais de `features/`.
3. **Les pages `app/` sont des coquilles** : `export { XxxPage as default } from "@/features/…"`.
4. **Un seul point d'entrée réseau : `core/http`** — les features n'utilisent
   jamais `axios`/`fetch` directement.
5. **Une feature importe une autre feature** uniquement par son `index.ts`
   (ex. `useBorrows` ↔ invalidation des livres).

## Tableaux : tri, pagination, jointures (`core/lib/table.ts`)

- `createTableSlice<Key>()` étend un store zustand d'une part
  `TableSliceState<Key>` (`sortKey`, `sortDirection`, `page`, `pageSize` +
  setters). La recherche/filtre réinitialise la page (`page: 1`).
- `sortRows` + `paginate` (helpers purs) appliqués dans les composants « page »
  sur les données déjà filtrées ; composants partagés `TableSortHeader` et
  `TablePagination` (`components/app/`).
- Ex. : `interface BooksState extends TableSliceState<BookSortKey> { … }` puis
  `create<BooksState>((set) => ({ ...createTableSlice<BookSortKey>()(set), … }))`.
- **Jointures côté client** : le backend renvoie des ids (ex. `Borrow.bookId`).
  Résoudre les noms dans un hook dédié (`useBorrowsView`) qui croise les caches
  React Query (ex. `useBooks()`) plutôt que dans le composant.

## Couche HTTP et erreurs (`core/http`)

- Intercepteur requête : ajoute `Authorization: Bearer <token>` (sauf `skipAuth`).
- Intercepteur réponse : retries réseau idempotents (optionnel), normalise toute
  erreur en `ApiError` (`NETWORK`, `TIMEOUT`, `UNAUTHORIZED`, `FORBIDDEN`,
  `NOT_FOUND`, `VALIDATION`, `CONFLICT`, `SERVER`, `UNKNOWN`) avec un message
  clair en français ; en cas de 401 → purge session + événement
  `AUTH_UNAUTHORIZED_EVENT` (traité dans `providers.tsx` → redirection /login).

## Session & authentification

- **`features/auth/store.ts`** : store zustand de la session, adossé à
  `core/lib/auth-storage.ts` (localStorage, compatible SSR). Hydraté une fois au
  démarrage dans `providers.tsx`.
- Hook `useAuth()` → `{ session, isAuthenticated, isAdmin, isHydrating, login, logout }`.
- La sidebar (`components/app/dashboard-shell.tsx`) filtre les entrées selon le rôle.
- Rôles : `Admin` et `User` (fournis par le backend dans `user.role[].roleName`).

## Particularités du contrat API (backend Spring Boot)

- Dates des **emprunts** : chaînes `"dd-MM-yyyy"` → formater via `core/lib/format.ts`.
- Dates des **réservations** : millisecondes epoch → `formatEpochMs(…)`.
- `GET /admin/users` renvoie le hash bcrypt (`password`) → jamais affiché.
- `POST /borrow` répond par un **message texte** (toast success).
- `PATCH /api/reservations/{id}/annuler` : CORS du backend limité à
  `http://localhost:4200` — pour la prod, préférer des `rewrites` dans
  `next.config.ts` (zéro CORS).

## Ajouter une feature (checklist)

1. Créer `features/<nom>/api.ts` (via `core/http`), `types.ts` (+ schéma zod).
2. Créer `store.ts` (zustand) pour l'état local UI.
3. Créer `hooks/index.ts` : queries + mutations React Query (avec toasts + invalidation).
4. Créer `components/` : les composants + le composant « page ».
5. Créer `index.ts` (baril) et la route fine dans `app/`.