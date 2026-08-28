-- V2 : données de démonstration.
-- Noms exacts conformes au PDF de l'épreuve.

-- role : ids générés par IDENTITY
INSERT INTO role (role_name) VALUES ('Admin'), ('User');

-- users : noms exacts du PDF (A1=marie, A2=paul, A3=sophie)
INSERT INTO users (user_id, username, name, password) VALUES
    (1, 'admin',  'Administrateur', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696'),
    (2, 'marie',  'Adhérent A1',    '$2b$10$HIUSHKkycC2ueNEQB9pD0.vm9E1kTf6kIgYLJyEtzySaSvpK6bMk2'),
    (3, 'paul',   'Adhérent A2',    '$2b$10$bG3/ntUJPp7S4m37JH2NceXiTqY6QImddrUWcgUvRfCxYpwHEBGGm'),
    (4, 'sophie', 'Adhérent A3',    '$2b$10$BVAJAaEZGAf8yzqcjlcCiuzIMV0bFJistOuiScSoRpXP.urts4Kz2');

INSERT INTO user_role (user_id, role_id) VALUES
    (1, (SELECT role_id FROM role WHERE role_name = 'Admin')),
    (2, (SELECT role_id FROM role WHERE role_name = 'User')),
    (3, (SELECT role_id FROM role WHERE role_name = 'User')),
    (4, (SELECT role_id FROM role WHERE role_name = 'User'));

-- books : noms exacts du PDF (L1 à L5)
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies) VALUES
    (1, 'L1', 'Auteur L1', 'Conte', 5),
    (2, 'L2', 'Auteur L2', 'Roman', 3),
    (3, 'L3', 'Auteur L3', 'Science-fiction', 4),
    (4, 'L4', 'Auteur L4', 'Roman', 2),
    (5, 'L5', 'Auteur L5', 'Fantasy', 6),
    (6, 'L6', 'Auteur L6', 'Aventure', 2);

-- emprunts de démonstration (historique)
INSERT INTO borrow (book_id, user_id, issue_date, due_date, return_date) VALUES
    (1, 2, '2026-07-20 10:00:00', '2026-07-27 10:00:00', '2026-07-25 14:30:00'), -- L1 rendu par A1
    (3, 2, '2026-08-01 09:15:00', '2026-08-08 09:15:00', NULL),                  -- L3 en cours par A1
    (5, 3, '2026-08-05 16:45:00', '2026-08-12 16:45:00', NULL);                  -- L5 en cours par A2

-- Avancer la séquence
SELECT setval('hibernate_sequence', 100, true);
