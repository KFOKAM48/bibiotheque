#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Initialisation de la base au premier démarrage (bonus de l'épreuve).
#
# Le backend crée les tables via Hibernate (ddl-auto=update), mais personne ne
# crée le compte administrateur ni aucun livre. Ce script attend que les tables
# existent, puis insère :
#   - les rôles Admin / User
#   - le compte admin (mot de passe : admin123, haché en BCrypt)
#   - trois livres de démonstration
#   - avance la séquence hibernate_sequence pour éviter les collisions d'ID
#     après les INSERT explicites (user_id = 1, book_id = 1..3)
# Il est idempotent : on peut le relancer sans rien casser.
# ---------------------------------------------------------------------------
set -euo pipefail

PSQL=(psql -h "${DB_HOST}" -U "${DB_USER}" -d "${DB_NAME}" -v ON_ERROR_STOP=1)

echo "[db-init] Attente de la création des tables par Hibernate..."
for i in $(seq 1 60); do
  if "${PSQL[@]}" -tAc "SELECT to_regclass('public.users');" 2>/dev/null | grep -q users; then
    echo "[db-init] Tables présentes (essai $i)."
    break
  fi
  if [ "$i" -eq 60 ]; then
    echo "[db-init] ERREUR : tables jamais créées après 5 minutes." >&2
    exit 1
  fi
  sleep 5
done

# --- Rôles (idempotent : pas de contrainte d'unicité sur role_name) ---------
"${PSQL[@]}" -c "INSERT INTO role (role_name)
                 SELECT 'Admin' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');"
"${PSQL[@]}" -c "INSERT INTO role (role_name)
                 SELECT 'User' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'User');"
# Séance 4 : rôles du module Réservation
"${PSQL[@]}" -c "INSERT INTO role (role_name)
                 SELECT 'ADHERENT' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'ADHERENT');"
"${PSQL[@]}" -c "INSERT INTO role (role_name)
                 SELECT 'BIBLIOTHECAIRE' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'BIBLIOTHECAIRE');"

# --- Compte administrateur (BCrypt de 'admin123') ---------------------------
ADMIN_EXISTS=$("${PSQL[@]}" -tAc "SELECT COUNT(*) FROM users WHERE username = 'admin';")
if [ "$ADMIN_EXISTS" = "0" ]; then
  echo "[db-init] Création du compte admin (admin / admin123)."
  "${PSQL[@]}" -c "INSERT INTO users (user_id, username, name, password)
                   VALUES (1, 'admin', 'Administrateur',
                           '\$2b\$10\$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696');"
  "${PSQL[@]}" -c "INSERT INTO user_role (user_id, role_id)
                   VALUES (1, (SELECT role_id FROM role WHERE role_name = 'Admin'));"
fi

# --- Livres de démonstration -------------------------------------------------
BOOK_COUNT=$("${PSQL[@]}" -tAc "SELECT COUNT(*) FROM books;")
if [ "$BOOK_COUNT" = "0" ]; then
  echo "[db-init] Insertion des livres de démonstration."
  "${PSQL[@]}" -c "INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
                   VALUES (1, 'Le Petit Prince', 'Antoine de Saint-Exupéry', 'Conte', 5),
                          (2, '1984', 'George Orwell', 'Science-fiction', 3),
                          (3, 'L''Étranger', 'Albert Camus', 'Roman', 4);"
fi

# --- Séquence Hibernate (évite les collisions d'ID après insertion manuelle) -
"${PSQL[@]}" -c "SELECT setval('hibernate_sequence', 100, true);" 2>/dev/null \
  || echo "[db-init] (pas de séquence hibernate_sequence, rien à ajuster)"

echo "[db-init] Terminé."
