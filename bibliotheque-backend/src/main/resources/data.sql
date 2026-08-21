-- ============================================
-- Données de test pour le module Réservation
-- 10 livres + 3 utilisateurs de test
-- ============================================

-- Livres (certains disponibles, certains indisponibles pour tester RG-01)
INSERT INTO "Books" ("book_id", "book_name", "book_author", "book_genre", "no_of_copies") VALUES
(1,  'Le Petit Prince',          'Antoine de Saint-Exupéry',  'Conte',          3),
(2,  'L''Étranger',              'Albert Camus',              'Roman',          0),
(3,  'Les Misérables',           'Victor Hugo',               'Roman',          2),
(4,  'Germinal',                 'Émile Zola',                'Roman',          0),
(5,  'Madame Bovary',            'Gustave Flaubert',          'Roman',          1),
(6,  'Le Rouge et le Noir',      'Stendhal',                  'Roman',          0),
(7,  'Notre-Dame de Paris',      'Victor Hugo',               'Roman',          4),
(8,  'Candide',                  'Voltaire',                  'Philosophie',    0),
(9,  'Du côté de chez Swann',    'Marcel Proust',             'Roman',          2),
(10, 'La Peste',                 'Albert Camus',              'Roman',          0);

-- Utilisateurs de test (mot de passe : "password123" encodé en BCrypt)
-- Rôle "Adhérent" = roleId 1
INSERT INTO "Role" ("role_id", "role_name") VALUES
(1, 'Adherent'),
(2, 'Admin');

INSERT INTO "users" ("user_id", "username", "name", "password") VALUES
(1, 'samuel.essino',  'Samuel Essino',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
(2, 'jean.dupont',    'Jean Dupont',    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
(3, 'marie.martin',   'Marie Martin',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy');

INSERT INTO "USER_ROLE" ("USER_ID", "ROLE_ID") VALUES
(1, 1),
(2, 1),
(3, 1);
