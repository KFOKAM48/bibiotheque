-- V2 : données de démonstration.
-- Comptes : admin / admin123 (Admin) — marie, paul, sophie / password123 (User).

-- role et borrow : ids générés par la colonne IDENTITY (aucun setval nécessaire).
INSERT INTO role (role_name) VALUES ('Admin'), ('User');

-- users et books utilisent hibernate_sequence (GenerationType.AUTO) :
-- ids explicites, puis avance de la séquence en fin de script.
INSERT INTO users (user_id, username, name, password) VALUES
    (1, 'admin',  'Administrateur', '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696'),
    (2, 'marie',  'Marie Dupont',   '$2b$10$HIUSHKkycC2ueNEQB9pD0.vm9E1kTf6kIgYLJyEtzySaSvpK6bMk2'),
    (3, 'paul',   'Paul Martin',    '$2b$10$bG3/ntUJPp7S4m37JH2NceXiTqY6QImddrUWcgUvRfCxYpwHEBGGm'),
    (4, 'sophie', 'Sophie Bernard', '$2b$10$BVAJAaEZGAf8yzqcjlcCiuzIMV0bFJistOuiScSoRpXP.urts4Kz2');

INSERT INTO user_role (user_id, role_id) VALUES
    (1, (SELECT role_id FROM role WHERE role_name = 'Admin')), -- admin  -> Admin
    (2, (SELECT role_id FROM role WHERE role_name = 'User')),  -- marie  -> User
    (3, (SELECT role_id FROM role WHERE role_name = 'User')),  -- paul   -> User
    (4, (SELECT role_id FROM role WHERE role_name = 'User'));  -- sophie -> User

INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies) VALUES
    (1, 'Le Petit Prince', 'Antoine de Saint-Exupéry', 'Conte', 5),
    (2, 'Les Misérables', 'Victor Hugo', 'Roman', 3),
    (3, '1984', 'George Orwell', 'Science-fiction', 4),
    (4, 'L''Étranger', 'Albert Camus', 'Roman', 2),
    (5, 'Harry Potter à l''école des sorciers', 'J. K. Rowling', 'Fantasy', 6),
    (6, 'Le Comte de Monte-Cristo', 'Alexandre Dumas', 'Aventure', 2);

INSERT INTO borrow (book_id, user_id, issue_date, due_date, return_date) VALUES
    (1, 2, '2026-07-20 10:00:00', '2026-07-27 10:00:00', '2026-07-25 14:30:00'), -- rendu
    (3, 2, '2026-08-01 09:15:00', '2026-08-08 09:15:00', NULL),                  -- en cours
    (5, 3, '2026-08-05 16:45:00', '2026-08-12 16:45:00', NULL);                  -- en cours

-- Les identifiants de users/books étant insérés explicitement, on avance la
-- séquence partagée pour que les prochaines créations via l'application ne collisionnent pas.
SELECT setval('hibernate_sequence', 100, true);
