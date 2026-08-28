-- =============================================================================
-- Jeu de donnees de test du module Reservation
-- =============================================================================
--
-- ATTENTION : ce fichier n'est PAS dans docker/postgres/init/ et c'est voulu.
-- Les scripts de init/ sont joues a la creation du volume, donc AVANT que
-- Hibernate (ddl-auto=update) n'ait cree les tables : un INSERT y echouerait.
-- Ce script se lance a la main, une fois l'application demarree au moins une
-- fois.
--
--   docker exec -i bibliotheque-postgres psql -U bibliotheque -d bibliotheque \
--     < docker/postgres/seed/donnees-de-test.sql
--
-- Le script est rejouable : il supprime d'abord tout ce qu'il a insere.
-- Il n'utilise que des identifiants >= 1000, reserves aux donnees de test, et
-- ne touche donc jamais aux donnees deja presentes en base.
--
-- Mot de passe des quatre adherents de test : password
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- 1. Nettoyage (rejouabilite)
-- -----------------------------------------------------------------------------
-- On supprime aussi les lignes creees par l'application qui pointent vers les
-- donnees de test, sans quoi les contraintes de cle etrangere bloqueraient.
DELETE FROM reservation WHERE id >= 1000 OR book_id >= 1000 OR member_id >= 1000;
DELETE FROM borrow      WHERE borrow_id >= 1000 OR book_id >= 1000 OR user_id >= 1000;
DELETE FROM user_role   WHERE user_id >= 1000;
DELETE FROM users       WHERE user_id >= 1000;
DELETE FROM books       WHERE book_id >= 1000;

-- -----------------------------------------------------------------------------
-- 2. Livres
-- -----------------------------------------------------------------------------
-- no_of_copies = 0 : livre indisponible, donc reservable (RG-01).
-- no_of_copies > 0 : livre disponible, toute reservation sera refusee en 409.
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies) VALUES
    (1001, 'Dune',           'Frank Herbert',  'Science-fiction', 0),
    (1002, 'Neuromancien',   'William Gibson', 'Science-fiction', 0),
    (1003, 'Fondation',      'Isaac Asimov',   'Science-fiction', 0),
    (1004, 'Hyperion',       'Dan Simmons',    'Science-fiction', 0),
    (1005, 'Le Hobbit',      'J.R.R. Tolkien', 'Fantasy',         3),
    (1006, 'Fahrenheit 451', 'Ray Bradbury',   'Science-fiction', 0);

-- -----------------------------------------------------------------------------
-- 3. Adherents
-- -----------------------------------------------------------------------------
-- Hash BCrypt du mot de passe "password", commun aux quatre comptes.
INSERT INTO users (user_id, username, name, password) VALUES
    (1010, 'steve.test', 'Steve Ngueno', '$2a$10$nbbSLsmlfI3H9Z.ZO9aV0OdJ4SW6XN5EkCb8xFL5xqWUFhR8FUrLG'),
    (1011, 'alice.test', 'Alice Martin', '$2a$10$nbbSLsmlfI3H9Z.ZO9aV0OdJ4SW6XN5EkCb8xFL5xqWUFhR8FUrLG'),
    (1012, 'bob.test',   'Bob Durand',   '$2a$10$nbbSLsmlfI3H9Z.ZO9aV0OdJ4SW6XN5EkCb8xFL5xqWUFhR8FUrLG'),
    (1013, 'carla.test', 'Carla Lopez',  '$2a$10$nbbSLsmlfI3H9Z.ZO9aV0OdJ4SW6XN5EkCb8xFL5xqWUFhR8FUrLG');

-- Le role est resolu par son nom : son identifiant varie d'une base a l'autre.
INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u
CROSS JOIN role r
WHERE u.user_id >= 1000
  AND r.role_name = 'User';

-- -----------------------------------------------------------------------------
-- 4. Reservations
-- -----------------------------------------------------------------------------
-- RG-04 est respectee dans les donnees : expiration_date = reservation_date + 7j.
-- Une reservation est active si son statut est EN_ATTENTE ou DISPONIBLE.
INSERT INTO reservation (id, book_id, member_id, reservation_date, expiration_date, status) VALUES
    -- Steve : 2 reservations actives, dont la plus ancienne sur Dune (tete de file)
    (1020, 1001, 1010, now() - interval '6 days',  now() + interval '1 day',   'EN_ATTENTE'),
    (1021, 1002, 1010, now() - interval '1 day',   now() + interval '6 days',  'DISPONIBLE'),

    -- Alice : 1 active sur Dune, posterieure a celle de Steve (pour prouver le FIFO)
    (1022, 1001, 1011, now() - interval '1 day',   now() + interval '6 days',  'EN_ATTENTE'),
    -- ... plus deux reservations dans un etat terminal (RG-06)
    (1023, 1003, 1011, now() - interval '10 days', now() - interval '3 days',  'ANNULEE'),
    (1024, 1004, 1011, now() - interval '12 days', now() - interval '5 days',  'EXPIREE'),

    -- Carla : une reservation honoree, donc inactive (RG-06)
    (1025, 1001, 1013, now() - interval '20 days', now() - interval '13 days', 'HONOREE'),

    -- Bob : exactement 3 reservations actives, il a atteint le plafond (RG-03).
    -- Sa reservation sur Dune est la 2e de la file, derriere celle de Steve.
    (1026, 1001, 1012, now() - interval '3 days',  now() + interval '4 days',  'EN_ATTENTE'),
    (1027, 1002, 1012, now() - interval '3 days',  now() + interval '4 days',  'EN_ATTENTE'),
    (1028, 1003, 1012, now() - interval '2 days',  now() + interval '5 days',  'DISPONIBLE'),

    -- Carla : active mais deja perimee, le planificateur la passera EXPIREE
    -- au prochain passage a l'heure pile.
    (1029, 1002, 1013, now() - interval '8 days',  now() - interval '1 day',   'EN_ATTENTE');

-- -----------------------------------------------------------------------------
-- 5. Emprunts en cours
-- -----------------------------------------------------------------------------
-- Rendre l'un de ces emprunts (PUT /borrow) libere la plus ancienne reservation
-- EN_ATTENTE du livre concerne, qui passe alors a DISPONIBLE.
INSERT INTO borrow (borrow_id, book_id, user_id, issue_date, due_date, return_date) VALUES
    (1030, 1001, 1011, now() - interval '3 days',  now() + interval '4 days',  NULL),
    (1031, 1002, 1012, now() - interval '4 days',  now() + interval '3 days',  NULL),
    -- Un emprunt deja rendu, pour l'historique
    (1032, 1005, 1010, now() - interval '30 days', now() - interval '23 days', now() - interval '25 days');

-- -----------------------------------------------------------------------------
-- 6. Sequences
-- -----------------------------------------------------------------------------
-- books, users et reservation partagent hibernate_sequence (GenerationType.AUTO).
-- On la place au-dela de la plage de test pour que l'application ne genere
-- jamais un identifiant deja pris.
SELECT setval('hibernate_sequence',
              GREATEST((SELECT last_value FROM hibernate_sequence), 2000));

-- borrow utilise sa propre sequence d'identite (GenerationType.IDENTITY).
SELECT setval(pg_get_serial_sequence('borrow', 'borrow_id'),
              GREATEST((SELECT COALESCE(MAX(borrow_id), 1) FROM borrow), 2000));

COMMIT;

-- -----------------------------------------------------------------------------
-- Recapitulatif
-- -----------------------------------------------------------------------------
\echo ''
\echo '=== Adherents (mot de passe : password) ==='
SELECT u.user_id AS "adherentId", u.username, u.name,
       count(*) FILTER (WHERE r.status IN ('EN_ATTENTE', 'DISPONIBLE')) AS "reservations actives"
FROM users u
LEFT JOIN reservation r ON r.member_id = u.user_id
WHERE u.user_id >= 1000
GROUP BY u.user_id, u.username, u.name
ORDER BY u.user_id;

\echo ''
\echo '=== Livres (0 exemplaire = indisponible = reservable) ==='
SELECT book_id AS "livreId", book_name, no_of_copies AS "exemplaires"
FROM books WHERE book_id >= 1000 ORDER BY book_id;

\echo ''
\echo '=== Reservations ==='
SELECT r.id, b.book_name AS livre, u.name AS adherent, r.status AS statut,
       to_char(r.expiration_date, 'YYYY-MM-DD HH24:MI') AS "expire le"
FROM reservation r
JOIN books b ON b.book_id = r.book_id
JOIN users u ON u.user_id = r.member_id
WHERE r.id >= 1000
ORDER BY r.id;
