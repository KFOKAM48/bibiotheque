-- =====================================================
-- RESET + INSERTION DES DONNEES DE TEST (module Reservation)
-- Remet la base dans l'etat de reference (donnees L1-L5, A1-A3) :
--   L1 = livre disponible (aucun emprunt)
--   L2, L3, L4, L5 = livres empruntes et non rendus (detenus par A3)
--   A1 = reservataire principal
--   A2 = adherant utilise pour tester le quota de 3
--   A3 = emprunteur de L2 a L5
-- =====================================================

-- 0. Purge de l'etat precedent (aucune reservation au depart, re-insertion propre)
DELETE FROM reservation;
DELETE FROM borrow;
DELETE FROM user_role WHERE user_id IN (SELECT user_id FROM users WHERE username IN ('A1', 'A2', 'A3'));
DELETE FROM users WHERE username IN ('A1', 'A2', 'A3');
DELETE FROM books WHERE book_name IN ('L1', 'L2', 'L3', 'L4', 'L5');

-- 1. Livres de test L1 a L5
--    L1 : disponible (copies >= 1)
--    L2 a L5 : empruntes et non rendus -> aucune copie disponible (no_of_copies = 0)
INSERT INTO books (book_name, book_author, book_genre, no_of_copies) VALUES
('L1', 'Antoine de Saint-Exupery', 'Conte', 3),          -- L1 : disponible
('L2', 'Albert Camus', 'Roman', 0),                       -- L2 : emprunte
('L3', 'Victor Hugo', 'Roman', 0),                         -- L3 : emprunte
('L4', 'Frank Herbert', 'Science-Fiction', 0),             -- L4 : emprunte
('L5', 'Isaac Asimov', 'Science-Fiction', 0);              -- L5 : emprunte

-- 2. Adherents de test A1, A2, A3 (mot de passe hash : user123)
INSERT INTO users (username, password, name) VALUES
('A1', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'A1'),
('A2', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'A2'),
('A3', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'A3');

-- 3. Attribuer le role User (role_id=2) aux nouveaux adherenats
INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, 2
FROM users u
WHERE u.username IN ('A1', 'A2', 'A3')
  AND NOT EXISTS (
      SELECT 1 FROM user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = 2
  );

-- 4. Emprunts de A3 sur L2 a L5 (non rendus)
INSERT INTO borrow (book_id, user_id, issue_date, due_date)
SELECT b.book_id, u.user_id, NOW(), NOW() + INTERVAL '7 days'
FROM books b
JOIN users u ON u.username = 'A3'
WHERE b.book_name IN ('L2', 'L3', 'L4', 'L5');

-- 5. Verification : tous les livres
SELECT book_id, book_name, book_author, book_genre, no_of_copies FROM books ORDER BY book_id;

-- 6. Verification : tous les utilisateurs avec roles
SELECT u.user_id, u.username, u.name, r.role_name
FROM users u
LEFT JOIN user_role ur ON u.user_id = ur.user_id
LEFT JOIN role r ON ur.role_id = r.role_id
ORDER BY u.user_id;

-- 7. Verification : emprunts de A3 (lignes par livre)
SELECT borrow_id, book_id, user_id, issue_date, return_date, due_date
FROM borrow
WHERE return_date IS NULL
ORDER BY book_id;