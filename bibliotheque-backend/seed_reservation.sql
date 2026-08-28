-- ============================================================================
-- seed_reservation.sql — Données de test pour l'évaluation module Réservation
-- ============================================================================
-- Usage :
--   psql -U postgres -h localhost -d kfokam_bibliotheque -f seed_reservation.sql
--   (mot de passe : Teddy)
--
-- Référentiel inséré :
--   L1 : livre disponible (1 copie) — RG-01 empêche la réservation
--   L2 : livre indisponible (0 copie), emprunté par A3, non rendu
--   L3 : livre indisponible (0 copie), emprunté par A3, non rendu
--   L4 : livre indisponible (0 copie), emprunté par A3, non rendu
--   L5 : livre indisponible (0 copie), emprunté par A3, non rendu
--   A1 : adhérent principal (réservataire)
--   A2 : adhérent qui saturera son quota (RG-03 : max 3 réservations)
--   A3 : adhérent emprunteur (détient L2 et L5, et les autres)
--
-- Règles de gestion couvertes :
--   RG-01 : réserver uniquement un livre indisponible (noOfCopies == 0)
--   RG-02 : une seule réservation active par livre par adhérent
--   RG-03 : max 3 réservations actives simultanées
--   RG-04 : dateExpiration = dateReservation + 7 jours
--   RG-05 : annulation = EN_ATTENTE ou DISPONIBLE uniquement
--   RG-06 : ANNULEE / EXPIREE / HONOREE → état figé
-- ============================================================================

-- 0. S'assurer que les rôles existent (idempotent)
INSERT INTO role (role_name)
SELECT 'Admin' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');

INSERT INTO role (role_name)
SELECT 'User' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'User');

-- ===========================================================================
-- 1. LIVRES
-- ===========================================================================

-- L1 : disponible — 1 copie, réservation bloquée par RG-01
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 1, 'Le Petit Prince', 'Antoine de Saint-Exupéry', 'Conte philosophique', 1
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 1);

-- L2 : indisponible — 0 copie, emprunté par A3
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 2, 'L''Étranger', 'Albert Camus', 'Roman', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 2);

-- L3 : indisponible — 0 copie, emprunté par A3
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 3, 'Les Misérables', 'Victor Hugo', 'Roman historique', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 3);

-- L4 : indisponible — 0 copie, emprunté par A3
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 4, 'Madame Bovary', 'Gustave Flaubert', 'Roman', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 4);

-- L5 : indisponible — 0 copie, emprunté par A3
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 5, 'Candide', 'Voltaire', 'Conte philosophique', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 5);

-- ===========================================================================
-- 2. ADHÉRENTS (rôle = User)
--    Mot de passe : admin123 (hash BCrypt identique au compte admin)
-- ===========================================================================

-- A1 : adhérent principal, réservataire
INSERT INTO users (user_id, username, name, password)
SELECT 2, 'adherent1', 'Adhérent Principal', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE user_id = 2);

INSERT INTO user_role (user_id, role_id)
SELECT 2, role_id FROM role WHERE role_name = 'User'
ON CONFLICT DO NOTHING;

-- A2 : adhérent qui saturera son quota (RG-03)
INSERT INTO users (user_id, username, name, password)
SELECT 3, 'adherent2', 'Adhérent Quota', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE user_id = 3);

INSERT INTO user_role (user_id, role_id)
SELECT 3, role_id FROM role WHERE role_name = 'User'
ON CONFLICT DO NOTHING;

-- A3 : adhérent emprunteur (détient L2 et L5, et les autres livres indisponibles)
INSERT INTO users (user_id, username, name, password)
SELECT 4, 'adherent3', 'Adhérent Emprunteur', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE user_id = 4);

INSERT INTO user_role (user_id, role_id)
SELECT 4, role_id FROM role WHERE role_name = 'User'
ON CONFLICT DO NOTHING;

-- ===========================================================================
-- 3. EMPRUNTS (non rendus → return_date = NULL)
--    A3 détient L2, L3, L4, L5 — tous empruntés et non rendus
-- ===========================================================================

-- Emprunt de L2 par A3 (échéance dans 7 jours)
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
SELECT 1, 2, 4, NOW() - INTERVAL '10 days', NULL, NOW() + INTERVAL '7 days'
WHERE NOT EXISTS (SELECT 1 FROM borrow WHERE borrow_id = 1);

-- Emprunt de L3 par A3 (échéance dans 5 jours)
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
SELECT 2, 3, 4, NOW() - INTERVAL '12 days', NULL, NOW() + INTERVAL '5 days'
WHERE NOT EXISTS (SELECT 1 FROM borrow WHERE borrow_id = 2);

-- Emprunt de L4 par A3 (échéance dans 3 jours)
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
SELECT 3, 4, 4, NOW() - INTERVAL '14 days', NULL, NOW() + INTERVAL '3 days'
WHERE NOT EXISTS (SELECT 1 FROM borrow WHERE borrow_id = 3);

-- Emprunt de L5 par A3 (échéance dans 10 jours)
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
SELECT 4, 5, 4, NOW() - INTERVAL '8 days', NULL, NOW() + INTERVAL '10 days'
WHERE NOT EXISTS (SELECT 1 FROM borrow WHERE borrow_id = 4);

-- ===========================================================================
-- 4. RÉSERVATIONS
--    A1 : réservataire principal (1 réservation EN_ATTENTE)
--    A2 : adhérent qui saturera son quota RG-03 (3 réservations EN_ATTENTE)
-- ===========================================================================

-- A1 : réservataire principal — 1 réservation sur L110 (indisponible)
INSERT INTO reservation (id, date_expiration, date_reservation, statut, adherent_id, livre_id)
SELECT 5, NOW() + INTERVAL '7 days', NOW() - INTERVAL '1 days', 'EN_ATTENTE', 2, 110
WHERE NOT EXISTS (SELECT 1 FROM reservation WHERE adherent_id = 2 AND livre_id = 110);

-- A2 : saturer le quota (RG-03) — 3 réservations EN_ATTENTE
-- Déjà 2 réservations (book 1 et 112) — ajout de la 3e
INSERT INTO reservation (id, date_expiration, date_reservation, statut, adherent_id, livre_id)
SELECT 6, NOW() + INTERVAL '7 days', NOW() - INTERVAL '1 days', 'EN_ATTENTE', 3, 111
WHERE NOT EXISTS (SELECT 1 FROM reservation WHERE adherent_id = 3 AND livre_id = 111);

-- ===========================================================================
-- 5. AVANCER LA SÉQUENCE HIBERNATE
--    (pour que les prochains ID auto-générés ne collisionnent pas)
-- ===========================================================================
SELECT setval('hibernate_sequence', 200, true);

-- ===========================================================================
-- 6. VÉRIFICATION
-- ===========================================================================

-- Rôles
SELECT '--- RÔLES ---' AS section;
SELECT role_id, role_name FROM role ORDER BY role_id;

-- Livres
SELECT '--- LIVRES ---' AS section;
SELECT book_id, book_name, no_of_copies FROM books WHERE book_id BETWEEN 1 AND 5 ORDER BY book_id;

-- Adhérents
SELECT '--- ADHÉRENTS ---' AS section;
SELECT u.user_id, u.username, u.name, r.role_name
FROM users u
JOIN user_role ur ON ur.user_id = u.user_id
JOIN role r ON r.role_id = ur.role_id
WHERE u.user_id BETWEEN 2 AND 4
ORDER BY u.user_id;

-- Emprunts
SELECT '--- EMPRUNTS (non rendus) ---' AS section;
SELECT b.borrow_id, b.book_id, bk.book_name, b.user_id, u.username,
       b.issue_date::date, b.due_date::date
FROM borrow b
JOIN books bk ON bk.book_id = b.book_id
JOIN users u ON u.user_id = b.user_id
WHERE b.return_date IS NULL
ORDER BY b.borrow_id;

-- Réservations par adhérent
SELECT '--- RÉSERVATIONS ---' AS section;
SELECT r.adherent_id, u.username, u.name, r.livre_id, bk.book_name, r.statut
FROM reservation r
JOIN users u ON u.user_id = r.adherent_id
JOIN books bk ON bk.book_id = r.livre_id
WHERE r.statut IN ('EN_ATTENTE', 'DISPONIBLE')
  AND r.adherent_id IN (2, 3, 4)
ORDER BY r.adherent_id, r.livre_id;

-- Résumé quota A2
SELECT '--- QUOTA A2 (max 3) ---' AS section;
SELECT r.adherent_id, u.username,
       COUNT(*) FILTER (WHERE r.statut IN ('EN_ATTENTE','DISPONIBLE')) AS reservations_actives,
       3 AS quota_max
FROM reservation r
JOIN users u ON u.user_id = r.adherent_id
WHERE r.adherent_id = 3
GROUP BY r.adherent_id, u.username;

-- Résumé emprunts A3
SELECT '--- EMPRUNTS A3 ---' AS section;
SELECT b.user_id, u.username, COUNT(*) AS nb_emprunts,
       ARRAY_AGG(b.book_id) AS livres
FROM borrow b
JOIN users u ON u.user_id = b.user_id
WHERE b.return_date IS NULL AND b.user_id = 4
GROUP BY b.user_id, u.username;
