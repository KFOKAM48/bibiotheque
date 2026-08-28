#!/bin/sh
# Attend que les tables existent, puis joue seed.sql.
#
# On ne peut pas se contenter d'attendre PostgreSQL : les tables sont créées
# par Hibernate au démarrage du backend, plusieurs dizaines de secondes après
# que la base accepte ses premières connexions.
set -e

HOST="${SEED_DB_HOST:-postgres-db}"
DB="${SEED_DB_NAME:-bibliotheque}"
USER="${SEED_DB_USER:-postgres}"

echo "[seed] attente des tables créées par Hibernate sur ${HOST}/${DB}..."

i=0
until [ "$(psql -h "$HOST" -U "$USER" -d "$DB" -tAc \
        "SELECT to_regclass('public.users') IS NOT NULL
            AND to_regclass('public.books') IS NOT NULL
            AND to_regclass('public.hibernate_sequence') IS NOT NULL" 2>/dev/null)" = "t" ]; do
    i=$((i + 1))
    if [ "$i" -gt 90 ]; then
        echo "[seed] abandon : les tables ne sont pas apparues après 180 s."
        echo "[seed] le backend a-t-il démarré ? 'docker compose logs backend'"
        exit 1
    fi
    sleep 2
done

echo "[seed] tables présentes, insertion des données de départ."
psql -h "$HOST" -U "$USER" -d "$DB" -v ON_ERROR_STOP=1 -f /seed/seed.sql
echo "[seed] terminé — connectez-vous avec admin / admin123."
