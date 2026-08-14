# Captures d'écran — Partie 3 (Docker)

À déposer ici, avec exactement ces noms de fichiers :

| Fichier | Contenu |
|---|---|
| `docker-compose-ps.png` | Sortie de `docker compose ps` avec les trois services (`db`, `backend`, `frontend`) en cours d'exécution |
| `application.png` | L'application ouverte dans le navigateur (http://localhost:4200), connecté en tant qu'administrateur, avec au moins un livre visible dans la liste |

> Sur cette machine, le `docker compose up` entre en conflit avec le PostgreSQL
> local sur le port 5432. Deux options : arrêter le service local
> (`sudo systemctl stop postgresql`) avant le `docker compose up`, ou utiliser
> le PostgreSQL local comme dans le rapport.
