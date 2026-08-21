-- Comptes de depart : un administrateur et trois adherents A1, A2, A3.
--
-- Mots de passe (BCrypt, cout 10, produits avec le BCryptPasswordEncoder du
-- projet) :
--     admin / admin123      role Admin
--     A1    / a1123         role User
--     A2    / a2123         role User
--     A3    / a3123         role User
-- Les identifiants sont sensibles a la casse : c'est bien "A1", pas "a1".
--
-- Tout est ecrit de facon idempotente (WHERE NOT EXISTS / ON CONFLICT) : la
-- migration passe aussi bien sur une base vierge que sur une base ou le
-- DataSeeder avait deja cree "admin".

INSERT INTO role (role_name)
SELECT 'Admin' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');

INSERT INTO role (role_name)
SELECT 'User' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'User');

-- users.user_id n'est pas une colonne IDENTITY : c'est Hibernate qui l'alimente
-- depuis users_seq, par blocs de 50. On tire donc l'identifiant de cette meme
-- sequence plutot que de poser des valeurs en dur : chaque nextval consomme un
-- bloc que Hibernate ne redistribuera jamais, ce qui exclut toute collision de
-- cle primaire au prochain demarrage.
INSERT INTO users (user_id, username, name, password)
SELECT nextval('users_seq'), c.username, c.name, c.password
FROM (VALUES
    ('admin', 'Administrateur', '$2a$10$tcl21kTzgi6fuS2DbGlR1e/g77c5aS5o4H5qXyEYKrhh34sBDA4eG'),
    ('A1',    'Adherent A1',    '$2a$10$UdWhJchLDsQycI7nVdyEQOCSSlBxz4eqG/IurtRliuirfRVUFwAMO'),
    ('A2',    'Adherent A2',    '$2a$10$ufDVIy6mc3zJ0Su34r61bulhAJG1AYhyB48txwCHf47gxGCyQLDk6'),
    ('A3',    'Adherent A3',    '$2a$10$lZjvnZ7kswWpQNErk/HSUeTt8SSUMZnYYLeznveDm9iABbG/XZWgu')
) AS c(username, name, password)
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.username = c.username);

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u
JOIN role r ON r.role_name = CASE WHEN u.username = 'admin' THEN 'Admin' ELSE 'User' END
WHERE u.username IN ('admin', 'A1', 'A2', 'A3')
ON CONFLICT DO NOTHING;
