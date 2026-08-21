-- Cree le compte administrateur initial.
--
-- A jouer MANUELLEMENT, apres le premier demarrage de l'application
-- (c'est Hibernate qui cree les tables via ddl-auto=update) :
--
--   docker compose exec -T postgres psql -U bibliotheque -d bibliotheque \
--       -f /dev/stdin < docker/postgres/seed/admin.sql
--
-- Ce script n'est volontairement PAS dans docker/postgres/init/ : les scripts
-- de ce repertoire tournent a la creation du conteneur, avant que les tables
-- n'existent, et echoueraient.
--
-- Identifiants : admin / admin123   (mot de passe de developpement)
-- Le hash ci-dessous est un BCrypt de "admin123", conforme au
-- BCryptPasswordEncoder declare dans WebSecurityConfiguration.
--
-- Le script est idempotent : le rejouer ne cree pas de doublon.

BEGIN;

-- 1. Le role "Admin" (la casse compte : JwtService construit l'autorite
--    "ROLE_" + roleName, et @PreAuthorize attend hasRole('Admin')).
INSERT INTO role (role_name)
SELECT 'Admin'
WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');

-- 2. L'utilisateur. user_id vient de hibernate_sequence : l'entite Users
--    utilise GenerationType.AUTO, un id fixe entrerait en collision avec
--    les utilisateurs crees ensuite par l'application.
INSERT INTO users (user_id, username, name, password)
SELECT nextval('hibernate_sequence'),
       'admin',
       'Administrateur',
       '$2a$10$TQhjnrKX2S9QjuZXYiLXo.yfT4Tgc.MJJBpgQwAkNnlQ5gHMRnNqi'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

-- 3. L'association utilisateur <-> role.
INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u
CROSS JOIN role r
WHERE u.username = 'admin'
  AND r.role_name = 'Admin'
  AND NOT EXISTS (
      SELECT 1 FROM user_role ur
      WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id
  );

COMMIT;
