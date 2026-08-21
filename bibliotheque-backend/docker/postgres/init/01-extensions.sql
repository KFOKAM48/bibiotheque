-- Joue une seule fois, a la creation du volume de donnees.
-- La base, l'utilisateur et le mot de passe sont deja crees par l'image
-- via POSTGRES_DB / POSTGRES_USER / POSTGRES_PASSWORD.

-- Recherche insensible aux accents/casse sur les titres et auteurs.
CREATE EXTENSION IF NOT EXISTS unaccent;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
