-- ============================================================
-- Seed : comptes par defaut (mot de passe unique pour tous : user123)
--   Administrateur : admin / user123   (role Admin)
--   Utilisateur    : user  / user123   (role User)
--   Adherents      : A1, A2, A3 / user123 (role User)
-- ============================================================

-- 1. Roles par defaut (crees uniquement s'ils n'existent pas)
INSERT INTO role (role_name)
SELECT 'Admin'
WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');

INSERT INTO role (role_name)
SELECT 'User'
WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'User');

-- 2. Utilisateur admin (cree uniquement s'il n'existe pas)
INSERT INTO users (username, password, name)
SELECT 'admin', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'Administrateur'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

-- 2b. Resynchronisation du mot de passe de TOUS les comptes sur user123
UPDATE users
SET password = '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG'
WHERE password IS DISTINCT FROM '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG';

-- 3. Utilisateur exemple (cree uniquement s'il n'existe pas)
INSERT INTO users (username, password, name)
SELECT 'user', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'Utilisateur'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'user');

-- 3b. Resynchronisation du mot de passe user123
UPDATE users
SET password = '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG'
WHERE username = 'user'
  AND password IS DISTINCT FROM '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG';

-- 3c. Resynchronisation des noms des adherents : exactement A1, A2, A3
UPDATE users SET name = 'A1' WHERE username = 'A1' AND name IS DISTINCT FROM 'A1';
UPDATE users SET name = 'A2' WHERE username = 'A2' AND name IS DISTINCT FROM 'A2';
UPDATE users SET name = 'A3' WHERE username = 'A3' AND name IS DISTINCT FROM 'A3';

-- 4. Liaisons utilisateurs <-> roles dans la table USER_ROLE
INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u
JOIN role r ON r.role_name = 'Admin'
WHERE u.username = 'admin'
  AND NOT EXISTS (
      SELECT 1 FROM user_role ur
      WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id
  );

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u
JOIN role r ON r.role_name = 'User'
WHERE u.username = 'user'
  AND NOT EXISTS (
      SELECT 1 FROM user_role ur
      WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id
  );

-- ============================================================
-- Seed : données de test du module Reservation (références)
--   L1 = livre disponible (aucun emprunt)
--   L2, L3, L4, L5 = livres empruntés et non rendus (par A3)
--   A1 = réservataire principal
--   A2 = adhérent utilisé pour tester le quota de 3
--   A3 = emprunteur de L2 à L5
-- ============================================================

-- 5. Livres L1 à L5 (créés uniquement s'ils n'existent pas)
INSERT INTO books (book_name, book_author, book_genre, no_of_copies)
SELECT 'L1', 'Antoine de Saint-Exupery', 'Conte', 3
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_name = 'L1');

INSERT INTO books (book_name, book_author, book_genre, no_of_copies)
SELECT 'L2', 'Albert Camus', 'Roman', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_name = 'L2');

INSERT INTO books (book_name, book_author, book_genre, no_of_copies)
SELECT 'L3', 'Victor Hugo', 'Roman', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_name = 'L3');

INSERT INTO books (book_name, book_author, book_genre, no_of_copies)
SELECT 'L4', 'Frank Herbert', 'Science-Fiction', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_name = 'L4');

INSERT INTO books (book_name, book_author, book_genre, no_of_copies)
SELECT 'L5', 'Isaac Asimov', 'Science-Fiction', 0
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_name = 'L5');

-- 6. Adhérents A1, A2, A3 (créés uniquement s'ils n'existent pas)
INSERT INTO users (username, password, name)
SELECT 'A1', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'A1'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'A1');

INSERT INTO users (username, password, name)
SELECT 'A2', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'A2'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'A2');

INSERT INTO users (username, password, name)
SELECT 'A3', '$2a$10$33G/VlD2wy8NTb8wBK4L0.iWC2in0ug0TnRi/f0J6XPBflsl0TPPG', 'A3'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'A3');

-- 7. Rôle User pour A1, A2, A3
INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u
JOIN role r ON r.role_name = 'User'
WHERE u.username IN ('A1', 'A2', 'A3')
  AND NOT EXISTS (
      SELECT 1 FROM user_role ur
      WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id
  );

-- 8. Emprunts de A3 sur L2 à L5 (non rendus)
INSERT INTO borrow (book_id, user_id, issue_date, due_date)
SELECT b.book_id, u.user_id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '7 days'
FROM books b
JOIN users u ON u.username = 'A3'
WHERE b.book_name IN ('L2', 'L3', 'L4', 'L5')
  AND NOT EXISTS (
      SELECT 1 FROM borrow br
      WHERE br.book_id = b.book_id AND br.user_id = u.user_id AND br.return_date IS NULL
  );
