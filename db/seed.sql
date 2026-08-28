-- Amorçage de la base : compte administrateur + quelques livres.
--
-- Ce script est joué APRÈS le démarrage du backend, jamais avant : c'est
-- Hibernate (ddl-auto=update) qui crée les tables, pas PostgreSQL. Le placer
-- dans /docker-entrypoint-initdb.d ne marcherait donc pas — à cet instant-là,
-- aucune table n'existe encore.
--
-- Chaque insertion est conditionnelle : rejouer le script ne crée pas de
-- doublon, et `docker compose up` sur une base déjà peuplée ne casse rien.

-- 1. Les deux rôles. JwtService.getAuthority préfixe roleName par "ROLE_",
--    les valeurs en base sont donc bien "Admin" et "User", pas "ROLE_ADMIN".
INSERT INTO role (role_name)
SELECT 'Admin' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');

INSERT INTO role (role_name)
SELECT 'User' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'User');

-- 2. L'administrateur. Le mot de passe est un hachage BCrypt de "admin123" :
--    WebSecurityConfiguration déclare un BCryptPasswordEncoder, un mot de
--    passe en clair ne serait jamais accepté.
INSERT INTO users (user_id, username, name, password)
SELECT 1, 'admin', 'Administrateur',
       '$2b$10$RN5ij7XXjDpRBALhITW.2uzYGontX4U9c9ZRH5i3e.5l6RvkjZ696'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u, role r
WHERE u.username = 'admin'
  AND r.role_name = 'Admin'
  AND NOT EXISTS (
      SELECT 1 FROM user_role ur
      WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id
  );

-- 3. Quelques livres, pour que la liste ne soit pas vide au premier écran.
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 10, 'L''Étranger', 'Albert Camus', 'Roman', 3
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 10);

INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 11, 'Le Petit Prince', 'Antoine de Saint-Exupéry', 'Conte', 5
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 11);

INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 12, 'Une si longue lettre', 'Mariama Bâ', 'Roman épistolaire', 2
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 12);

INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT 13, 'Ville cruelle', 'Eza Boto', 'Roman', 4
WHERE NOT EXISTS (SELECT 1 FROM books WHERE book_id = 13);

-- 4. Le point qu'on oublie toujours.
--    Users et Books sont annotés GenerationType.AUTO : ils PARTAGENT la
--    séquence hibernate_sequence. Les ids posés à la main ci-dessus ne la font
--    pas avancer — sans ce setval, le prochain save() depuis l'application
--    réutiliserait l'id 1 et entrerait en collision.
SELECT setval('hibernate_sequence',
              GREATEST(100, (SELECT last_value FROM hibernate_sequence)));
