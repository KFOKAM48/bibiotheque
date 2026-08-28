-- ============================================================
-- Données de test — Module Réservation (Séance 2)
--
-- Prérequis : les tables existent (Hibernate ddl-auto=update)
--             et le script init.sh a déjà créé admin + 5 livres.
-- ============================================================

-- ------------------------------------------------------------------
-- 1. Adhérents A1, A2, A3  (rôle User)
-- ------------------------------------------------------------------
INSERT INTO users (user_id, username, name, password) VALUES
  (10, 'a1', 'Adhérent A1 (Réservataire principal)',
   '$2b$12$XecjqjthYtEfUiixJ.TgEuMxEdeDQME8k1gcX9Qb3uXPdmdd7v.fS'),
  (11, 'a2', 'Adhérent A2 (Sature le quota)',
   '$2b$12$h5JohdNez5DvHL8JTGZyz.fayWnhlIB9QxYkErvO.52WkMZe7b0sy'),
  (12, 'a3', 'Adhérent A3 (Emprunteur)',
   '$2b$12$3dDdQLA/PQfRM4dZ7xePl.pM9XUARY3ayyFd6aLHQmeIr9C9CXr9O')
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO user_role (user_id, role_id) VALUES
  (10, 2),   -- A1 → User
  (11, 2),   -- A2 → User
  (12, 2)    -- A3 → User
ON CONFLICT DO NOTHING;

-- ------------------------------------------------------------------
-- 2. Ajuster les livres
--
--    L1  (book_id=1)  : 1 copie  → Disponible
--    L2  (book_id=2)  : 0 copies → Emprunté par A3
--    L3  (book_id=3)  : 0 copies → Emprunté par A3
--    L4  (book_id=4)  : 0 copies → Emprunté par A3
--    L5  (book_id=5)  : 0 copies → Emprunté par A3
-- ------------------------------------------------------------------
UPDATE books SET no_of_copies = 1 WHERE book_id = 1;   -- L1 disponible
UPDATE books SET no_of_copies = 0 WHERE book_id = 2;   -- L2 emprunté
-- L3, L4, L5 déjà à 0 dans la base actuelle

-- ------------------------------------------------------------------
-- 3. Emprunts : A3 détient L2, L3, L4, L5
-- ------------------------------------------------------------------
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, due_date, return_date)
VALUES
  (10, 2, 12, NOW() - INTERVAL '5 days', NOW() + INTERVAL '2 days', NULL),
  (11, 3, 12, NOW() - INTERVAL '4 days', NOW() + INTERVAL '3 days', NULL),
  (12, 4, 12, NOW() - INTERVAL '3 days', NOW() + INTERVAL '4 days', NULL),
  (13, 5, 12, NOW() - INTERVAL '2 days', NOW() + INTERVAL '5 days', NULL)
ON CONFLICT (borrow_id) DO NOTHING;

-- ------------------------------------------------------------------
-- 4. Nettoyer les anciennes réservations (tests précédents)
-- ------------------------------------------------------------------
DELETE FROM reservation WHERE reservation_id IN (3, 5);

-- ------------------------------------------------------------------
-- 5. Réservations
--
--    A1  réserve L2  → EN_ATTENTE   (réservataire principal)
--    A2  réserve L3  → EN_ATTENTE   ┐
--    A2  réserve L4  → EN_ATTENTE   ├─ A2 sature son quota (3/3)
--    A2  réserve L5  → EN_ATTENTE   ┘
-- ------------------------------------------------------------------
INSERT INTO reservation (reservation_id, book_id, user_id,
                         date_reservation, date_expiration, statut)
VALUES
  -- A1 : réservataire principal — 1 réservation active
  (10, 2, 10, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),

  -- A2 : sature son quota — 3 réservations actives (RG-03)
  (11, 3, 11, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
  (12, 4, 11, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
  (13, 5, 11, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE')
ON CONFLICT (reservation_id) DO NOTHING;

-- ------------------------------------------------------------------
-- 6. Avancer la séquence Hibernate pour éviter les collisions
-- ------------------------------------------------------------------
SELECT setval('hibernate_sequence', 100, true);

-- ------------------------------------------------------------------
-- Vérification
-- ------------------------------------------------------------------
SELECT '=== LIVRES ===' AS section;
SELECT book_id, book_name, no_of_copies FROM books ORDER BY book_id;

SELECT '=== EMPRUNTS (A3 = user 12) ===' AS section;
SELECT b.borrow_id, b.book_id, bk.book_name, b.issue_date, b.due_date, b.return_date
FROM borrow b JOIN books bk ON b.book_id = bk.book_id
WHERE b.user_id = 12 ORDER BY b.borrow_id;

SELECT '=== RÉSERVATIONS ===' AS section;
SELECT r.reservation_id, r.book_id, bk.book_name, r.user_id, u.name, r.statut
FROM reservation r
  JOIN books bk ON r.book_id = bk.book_id
  JOIN users u ON r.user_id = u.user_id
ORDER BY r.reservation_id;

SELECT '=== QUOTA RÉSERVATIONS PAR ADHÉRENT ===' AS section;
SELECT r.user_id, u.name, COUNT(*) AS reservations_actives
FROM reservation r JOIN users u ON r.user_id = u.user_id
WHERE r.statut IN ('EN_ATTENTE', 'DISPONIBLE')
GROUP BY r.user_id, u.name;
