# Captures d'écran — Partie 3 (Docker) et preuves

Captures présentes dans ce dossier (générées avec une vraie session navigateur,
application en cours d'exécution) :

| Fichier | Contenu |
|---|---|
| `application.png` | L'application ouverte dans le navigateur, connecté en **administrateur** (`/books`), avec la liste des livres et les actions View/Edit/Delete |
| `borrow-book-user.png` | La même application vue **utilisateur** : page Borrow Books avec la liste des livres et les boutons Borrow |
| `login.png` | Page de connexion |

Capture restant à ajouter :

| Fichier | Contenu |
|---|---|
| `docker-compose-ps.png` | Sortie de `docker compose ps` avec les trois services (`db`, `backend`, `frontend`) en cours d'exécution |

> Pour `docker-compose-ps.png` : sur cette machine, `docker compose up` entre en
> conflit avec le PostgreSQL local sur le port 5432. Deux options : arrêter le
> service local (`sudo systemctl stop postgresql`) avant le `docker compose up`,
> ou lancer les services sur une machine au réseau nominal, puis capturer
> `docker compose ps`.
