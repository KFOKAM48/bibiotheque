-- ============================================================================
-- init.sql — Création du premier compte administrateur (PostgreSQL)
-- ============================================================================
-- À exécuter UNE SEULE FOIS, APRÈS le premier démarrage du backend
-- (Hibernate doit avoir créé les tables : books, users, role, user_role, borrow).
--
-- Usage :
--   psql -U postgres -h localhost -d kfokam_bibliotheque -f init.sql
--   (mot de passe demandé : Teddy)
--
-- Le mot de passe du compte créé est : admin123  (hash BCrypt ci-dessous)
-- Le script est idempotent : le relancer ne crée pas de doublons.
-- ============================================================================

-- 1. Rôles (insérés seulement s'ils n'existent pas encore)
INSERT INTO role (role_name)
SELECT 'Admin' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');

INSERT INTO role (role_name)
SELECT 'User' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'User');

-- 2. Compte administrateur (user_id = 1)
INSERT INTO users (user_id, username, name, password)
SELECT 1, 'admin', 'Administrateur', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin')
  AND NOT EXISTS (SELECT 1 FROM users WHERE user_id = 1);

-- 3. Lien user -> rôle Admin
INSERT INTO user_role (user_id, role_id)
SELECT 1, role_id FROM role WHERE role_name = 'Admin'
ON CONFLICT DO NOTHING;

-- 4. Avance la séquence Hibernate au-delà des ids posés à la main
--    (users et books utilisent hibernate_sequence)
SELECT setval('hibernate_sequence', 100, true);

-- Vérification
SELECT u.user_id, u.username, u.name, r.role_name
FROM users u
JOIN user_role ur ON ur.user_id = u.user_id
JOIN role r ON r.role_id = ur.role_id;
