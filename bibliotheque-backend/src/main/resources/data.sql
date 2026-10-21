-- ============================================================
-- DONNÉES DE TEST — Module Réservation
-- Ce fichier est chargé automatiquement par Spring Boot au démarrage.
-- Il crée les données nécessaires pour tester les règles de gestion.
-- ============================================================

-- UTILISATEURS
-- Les mots de passe sont hashés en BCrypt (algo utilisé par Spring Security)
INSERT INTO users (user_id, username, name, password) VALUES
(1, 'admin', 'Administrateur', '$2a$10$zqppbF0tofCi0d2A8lOa6.gU.unzZHU5U9HamoqGc4yLPKEsuKUCy'),
(2, 'a1',    'Adhérent Principal', '$2a$10$4PZRIey7P6kF7RiIvuWNKe0m2r7Hehq/EYPn/GFnTCBF6GHD/YTmi'),
(3, 'a2',    'Adhérent Quota', '$2a$10$nK8P2RybvPODgcu0tNyjq.am2Upb7Mqdc8rPsQqShbyCJ5UfJ1qlW'),
(4, 'a3',    'Adhérent Emprunteur', '$2a$10$5kWenaLaIDXPFoviSnpk3.fG8ZXxSi.ZkSUAIKPQbnguWTNOMs2wG');

-- RÔLES
INSERT INTO role (role_id, role_name) VALUES
(1, 'Admin'),
(2, 'User');

-- ASSOCIATION UTILISATEURS ↔ RÔLES
INSERT INTO user_role (user_id, role_id) VALUES
(1, 1),  -- admin → Admin
(2, 2),  -- a1 → User
(3, 2),  -- a2 → User
(4, 2);  -- a3 → User

-- LIVRES
-- L1 : disponible (3 exemplaires)
-- L2-L5 : empruntés (0 exemplaires)
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies) VALUES
(1, 'Livre Disponible 1', 'Auteur L1', 'Fiction', 3),
(2, 'Livre Emprunté 2',   'Auteur L2', 'Science', 0),
(3, 'Livre Emprunté 3',   'Auteur L3', 'Histoire', 0),
(4, 'Livre Emprunté 4',   'Auteur L4', 'Philosophie', 0),
(5, 'Livre Emprunté 5',   'Auteur L5', 'Roman', 0);

-- EMPRUNTS (A3 détient L2, L3, L4, L5 — non rendus)
INSERT INTO borrow (borrow_id, user_id, book_id, issue_date, due_date, return_date) VALUES
(1, 4, 2, NOW(), NOW() + INTERVAL '7 days', NULL),
(2, 4, 3, NOW(), NOW() + INTERVAL '7 days', NULL),
(3, 4, 4, NOW(), NOW() + INTERVAL '7 days', NULL),
(4, 4, 5, NOW(), NOW() + INTERVAL '7 days', NULL);

-- RÉSERVATIONS
-- A2 : 3 réservations actives (quota saturé → RG-03)
-- A1 : 1 réservation active
INSERT INTO reservation (reservation_id, user_id, book_id, date_reservation, date_expiration, statut) VALUES
(1, 3, 2, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
(2, 3, 3, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
(3, 3, 4, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
(4, 2, 5, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE');

-- Remettre les séquences à jour pour éviter les conflits d'IDs
SELECT setval('hibernate_sequence', 10);
SELECT setval('borrow_borrow_id_seq', 5);
SELECT setval('reservation_reservation_id_seq', 5);
