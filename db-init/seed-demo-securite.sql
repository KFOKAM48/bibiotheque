-- ============================================================================
-- Données de démonstration — Séance 4 : Sécuriser le module Réservation
--
-- Comptes prêts pour le passage devant le formateur :
--   - adherent1      / demo123   (rôle ADHERENT, 1 réservation à son nom)
--   - adherent2      / demo123   (rôle ADHERENT, 1 réservation à son nom)
--   - bibliothecaire / demo123   (rôle BIBLIOTHECAIRE)
--
-- Prérequis : les tables existent (Hibernate ddl-auto=update), les rôles
-- ADHERENT / BIBLIOTHECAIRE existent (créés par init.sh), et les livres 2 et 3
-- sont indisponibles (no_of_copies = 0) pour rester compatible RG-01.
-- Script idempotent : on peut le relancer sans rien casser.
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. Comptes de démonstration (mot de passe haché : 'demo123')
-- ---------------------------------------------------------------------------
INSERT INTO users (user_id, username, name, password) VALUES
  (200, 'adherent1',      'Démo ADHERENT 1',       '$2a$10$NecujTXwImHo8kQdjyp0Ru862aZKoyWXbEa1X360Q22w4LFRK8WCi'),
  (201, 'adherent2',      'Démo ADHERENT 2',       '$2a$10$NecujTXwImHo8kQdjyp0Ru862aZKoyWXbEa1X360Q22w4LFRK8WCi'),
  (202, 'bibliothecaire', 'Démo BIBLIOTHECAIRE',   '$2a$10$NecujTXwImHo8kQdjyp0Ru862aZKoyWXbEa1X360Q22w4LFRK8WCi')
ON CONFLICT (user_id) DO NOTHING;

-- ---------------------------------------------------------------------------
-- 2. Affectation des rôles
-- ---------------------------------------------------------------------------
INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u, role r
WHERE u.username = 'adherent1' AND r.role_name = 'ADHERENT'
  AND NOT EXISTS (SELECT 1 FROM user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id);

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u, role r
WHERE u.username = 'adherent2' AND r.role_name = 'ADHERENT'
  AND NOT EXISTS (SELECT 1 FROM user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id);

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u, role r
WHERE u.username = 'bibliothecaire' AND r.role_name = 'BIBLIOTHECAIRE'
  AND NOT EXISTS (SELECT 1 FROM user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id);

-- ---------------------------------------------------------------------------
-- 3. Réservations : un adhérent de démo au moins pour chacun
--    (livres 2 et 3 indisponibles => compatibles RG-01)
-- ---------------------------------------------------------------------------
INSERT INTO reservation (book_id, user_id, date_reservation, date_expiration, statut)
SELECT bk.book_id, u.user_id, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'
FROM books bk, users u
WHERE u.username = 'adherent1' AND bk.book_id = 2 AND bk.no_of_copies = 0
  AND NOT EXISTS (SELECT 1 FROM reservation r WHERE r.user_id = u.user_id AND r.book_id = bk.book_id);

INSERT INTO reservation (book_id, user_id, date_reservation, date_expiration, statut)
SELECT bk.book_id, u.user_id, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'
FROM books bk, users u
WHERE u.username = 'adherent2' AND bk.book_id = 3 AND bk.no_of_copies = 0
  AND NOT EXISTS (SELECT 1 FROM reservation r WHERE r.user_id = u.user_id AND r.book_id = bk.book_id);

-- ---------------------------------------------------------------------------
-- Vérification
-- ---------------------------------------------------------------------------
SELECT '=== COMPTES DE DÉMO (Séance 4) ===' AS section;
SELECT u.user_id, u.username, u.name, r.role_name
FROM users u
JOIN user_role ur ON ur.user_id = u.user_id
JOIN role r ON r.role_id = ur.role_id
WHERE u.user_id IN (200, 201, 202)
ORDER BY u.user_id;

SELECT '=== RÉSERVATIONS DES ADHÉRENTS DE DÉMO ===' AS section;
SELECT r.reservation_id, r.user_id, u.username, r.book_id, r.statut
FROM reservation r JOIN users u ON r.user_id = u.user_id
WHERE u.user_id IN (200, 201)
ORDER BY r.reservation_id;