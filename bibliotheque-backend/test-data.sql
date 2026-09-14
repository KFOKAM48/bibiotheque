-- Script de configuration des données de test pour la réservation
-- L1: livre disponible (aucun emprunt en cours)
-- L2, L3, L4, L5: quatre livres tous empruntés et non rendus
-- A1: adherent (réservataire principal)
-- A2: adherent (celui qui saturera son quota)
-- A3: adherent (l'emprunteur qui détient L2 à L5)

-- ============================================
-- 0. MISE À JOUR DE LA SÉQUENCE HIBERNATE
-- ============================================
-- Mettre à jour la séquence pour éviter les conflits d'IDs
SELECT setval('hibernate_sequence', 1000);

-- ============================================
-- 1. CRÉER LES ADHÉRENTS A1, A2, A3
-- ============================================
-- Les mots de passe sont hashés en bcrypt (admin123)

-- A1: Réservataire principal
INSERT INTO users (user_id, name, username, password)
VALUES (2, 'A1 - Réservataire Principal', 'a1', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696')
ON CONFLICT (user_id) DO NOTHING;

-- A2: Celui qui saturera son quota (3 réservations max)
INSERT INTO users (user_id, name, username, password)
VALUES (3, 'A2 - Sateur de Quota', 'a2', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696')
ON CONFLICT (user_id) DO NOTHING;

-- A3: L'emprunteur qui détient L2 à L5
INSERT INTO users (user_id, name, username, password)
VALUES (4, 'A3 - Emprunteur', 'a3', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696')
ON CONFLICT (user_id) DO NOTHING;

-- Assigner le rôle User aux 3 adherents
INSERT INTO user_role (user_id, role_id) VALUES (2, 2) ON CONFLICT DO NOTHING;
INSERT INTO user_role (user_id, role_id) VALUES (3, 2) ON CONFLICT DO NOTHING;
INSERT INTO user_role (user_id, role_id) VALUES (4, 2) ON CONFLICT DO NOTHING;

-- ============================================
-- 2. MODIFIER LES LIVRES EXISTANTS
-- ============================================

-- L1 (book_id 10): garder disponible (3 copies)
UPDATE books SET book_name = 'L1 - Livre Disponible', no_of_copies = 3 WHERE book_id = 10;

-- L2 (book_id 11): mettre à 0 copies (emprunté)
UPDATE books SET book_name = 'L2 - Livre Emprunté', no_of_copies = 0 WHERE book_id = 11;

-- L3 (book_id 12): mettre à 0 copies (emprunté)
UPDATE books SET book_name = 'L3 - Livre Emprunté', no_of_copies = 0 WHERE book_id = 12;

-- L4 (book_id 13): mettre à 0 copies (emprunté)
UPDATE books SET book_name = 'L4 - Livre Emprunté', no_of_copies = 0 WHERE book_id = 13;

-- ============================================
-- 3. CRÉER L5 (5ème livre emprunté)
-- ============================================
-- Utiliser une séquence pour le prochain ID
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
VALUES (14, 'L5 - Livre Emprunté', 'Auteur L5', 'Roman', 0)
ON CONFLICT (book_id) DO NOTHING;

-- ============================================
-- 4. CRÉER LES EMPRUNTS POUR A3 (L2 À L5)
-- ============================================
-- A3 détient L2, L3, L4, L5

-- Emprunt de L2 par A3
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
VALUES (1, 11, 4, NOW(), NULL, NOW() + INTERVAL '7 days')
ON CONFLICT (borrow_id) DO NOTHING;

-- Emprunt de L3 par A3
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
VALUES (2, 12, 4, NOW(), NULL, NOW() + INTERVAL '7 days')
ON CONFLICT (borrow_id) DO NOTHING;

-- Emprunt de L4 par A3
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
VALUES (3, 13, 4, NOW(), NULL, NOW() + INTERVAL '7 days')
ON CONFLICT (borrow_id) DO NOTHING;

-- Emprunt de L5 par A3
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, return_date, due_date)
VALUES (4, 14, 4, NOW(), NULL, NOW() + INTERVAL '7 days')
ON CONFLICT (borrow_id) DO NOTHING;

-- ============================================
-- 5. VÉRIFICATION
-- ============================================
SELECT 'LIVRES:' as info;
SELECT book_id, book_name, no_of_copies FROM books ORDER BY book_id;

SELECT 'ADHERENTS:' as info;
SELECT user_id, name, username FROM users ORDER BY user_id;

SELECT 'EMPRUNTS:' as info;
SELECT borrow_id, book_id, user_id, issue_date, return_date, due_date FROM borrow ORDER BY borrow_id;
