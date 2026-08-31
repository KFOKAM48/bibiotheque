-- =====================================================================
-- Jeu de donnees de demonstration — seances 2 et 3
--
--   docker exec -i bibliotheque-db psql -U bibliotheque -d bibliotheque \
--       < bibliotheque-backend/qa/jeu-de-donnees-demo.sql
--
-- Contenu conforme a audits/SEED_SETUP.md (titres, auteurs, genres, mots de
-- passe, emprunts, reservations), regles de demonstration conformes a
-- audits/SEANCE_3_CONSIGNES.md.
--
-- REJOUABLE : le script remet la base dans l'etat canonique a chaque
-- execution. La consigne de la seance 3 le demande explicitement — les
-- reservations expirent au bout de sept jours et le balayage RG-04 les passe
-- en EXPIREE, il faut donc recreer un jeu frais juste avant la demonstration.
--
-- CE QUI EST DETRUIT : toutes les reservations et tous les emprunts, ainsi que
-- les livres qui ne sont pas L1..L5. C'est voulu : le scenario doit etre
-- reproductible a l'identique. Les comptes, eux, ne sont jamais supprimes.
--
-- ---------------------------------------------------------------------
-- ETAT OBTENU
-- ---------------------------------------------------------------------
--   admin  admin123        Admin   (mot de passe non touche par ce script)
--   A1     A1Password123   User    une reservation active, sur L5
--   A2     A2Password123   User    trois reservations actives : quota RG-03 atteint
--   A3     A3Password123   User    detient L2, L3, L4 et L5
--
--   L1  Python Crash Course            3 en rayon  -> NON reservable (RG-01)
--   L2  Une breve histoire du temps    0 en rayon  -> emprunte par A3, reserve par A2
--   L3  Harry Potter a l'ecole...      0 en rayon  -> emprunte par A3, reserve par A2
--   L4  Clean Code                     0 en rayon  -> emprunte par A3, reserve par A2
--   L5  Effective Java                 0 en rayon  -> emprunte par A3, reserve par A1
--
-- ---------------------------------------------------------------------
-- UN ECART ASSUME AVEC SEED_SETUP.md
-- ---------------------------------------------------------------------
-- SEED_SETUP.md donne L1 a `noOfCopies = 0`. Les cinq livres seraient alors
-- reservables, et le scenario 6 de la seance 3 — « 409 sur RG-01 : reserver un
-- livre disponible » — deviendrait indemontrables, faute d'un seul livre en
-- rayon. SEANCE_3_CONSIGNES.md l'exige pourtant noir sur blanc :
--
--     « Au moins un livre disponible (noOfCopies > 0) pour provoquer le 409
--       RG-01 »
--
-- L1 est donc laisse a 3 exemplaires. Il ne porte ni emprunt ni reservation
-- dans SEED_SETUP.md : le reste du scenario est intact. Pour coller a la lettre
-- au document, remplacer les deux `3` de la colonne no_of_copies de L1 par des
-- `0` — en sachant ce que la demonstration y perd.
-- =====================================================================

BEGIN;

-- ---------------------------------------------------------------------
-- 1. Les deux roles de reference
-- ---------------------------------------------------------------------
INSERT INTO role (role_name)
SELECT 'Admin' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'Admin');

INSERT INTO role (role_name)
SELECT 'User' WHERE NOT EXISTS (SELECT 1 FROM role WHERE role_name = 'User');

-- ---------------------------------------------------------------------
-- 2. Les adherents A1, A2, A3
--
-- users.user_id n'est pas une colonne IDENTITY : c'est Hibernate qui
-- l'alimente depuis users_seq, par blocs de 50. On tire donc l'identifiant de
-- cette meme sequence plutot que de poser des valeurs en dur — chaque nextval
-- consomme un bloc qu'Hibernate ne redistribuera jamais, ce qui exclut toute
-- collision de cle primaire au prochain demarrage.
--
-- Empreintes BCrypt cout 10, prefixe 2a : exactement ce que produit le
-- BCryptPasswordEncoder de Spring Security.
-- ---------------------------------------------------------------------
INSERT INTO users (user_id, username, name, password)
SELECT nextval('users_seq'), c.username, c.name, c.password
FROM (VALUES
    ('A1', 'Adherent 1', '$2a$10$Q.WzlHQSQqLSQ9FsDubHZev7PBeyiqS0733zuPWyfJShNBIVu9wZC'),
    ('A2', 'Adherent 2', '$2a$10$CDCVsREyYQT1eLLPbhAiY.lDg6GO2a58o2/ejsH1AZ5Kf3eDZ4HMC'),
    ('A3', 'Adherent 3', '$2a$10$Xh23bSdm.spo2JBcOT51Rue5Mi2D7InpAvB0q80oDNuqbAIqosirm')
) AS c(username, name, password)
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.username = c.username);

-- Comptes de scenario : nom et mot de passe ramenes a la valeur documentee, pour
-- qu'ils s'ouvrent a coup sur le jour de la demonstration.
--
-- `admin` et les comptes personnels ne sont volontairement PAS touches : leur
-- mot de passe a pu etre change, et le reinitialiser sans prevenir couperait
-- l'acces a son proprietaire.
UPDATE users SET name = 'Adherent 1',
                 password = '$2a$10$Q.WzlHQSQqLSQ9FsDubHZev7PBeyiqS0733zuPWyfJShNBIVu9wZC'
WHERE username = 'A1';

UPDATE users SET name = 'Adherent 2',
                 password = '$2a$10$CDCVsREyYQT1eLLPbhAiY.lDg6GO2a58o2/ejsH1AZ5Kf3eDZ4HMC'
WHERE username = 'A2';

UPDATE users SET name = 'Adherent 3',
                 password = '$2a$10$Xh23bSdm.spo2JBcOT51Rue5Mi2D7InpAvB0q80oDNuqbAIqosirm'
WHERE username = 'A3';

-- ---------------------------------------------------------------------
-- 3. Habilitations : admin est Admin, A1 a A3 sont User
-- ---------------------------------------------------------------------
INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u, role r
WHERE u.username = 'admin' AND r.role_name = 'Admin'
ON CONFLICT DO NOTHING;

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM users u, role r
WHERE u.username IN ('A1', 'A2', 'A3') AND r.role_name = 'User'
ON CONFLICT DO NOTHING;

-- Un adherent ne doit pas trainer un role Admin herite d'un essai precedent :
-- il ne se heurterait plus aux 403 que la matrice d'autorisation doit montrer.
DELETE FROM user_role ur
USING users u, role r
WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id
  AND u.username IN ('A1', 'A2', 'A3') AND r.role_name <> 'User';

-- ---------------------------------------------------------------------
-- 4. Table rase sur les mouvements
--
-- Avant les livres : `reservation` et `borrow` les referencent par cle
-- etrangere (migrations V1 et V4), les supprimer ensuite echouerait.
-- ---------------------------------------------------------------------
DELETE FROM reservation;
DELETE FROM borrow;

-- ---------------------------------------------------------------------
-- 5. Les cinq livres du scenario
--
-- books.book_id suit la meme logique que users.user_id : sequence books_seq,
-- pas de colonne IDENTITY.
--
-- Le titre porte le code L1..L5 en prefixe : c'est sous ce nom que les
-- consignes designent les livres, et c'est ce qui apparait dans les messages
-- du serveur — « le livre "L1 — Python Crash Course" est disponible ».
-- ---------------------------------------------------------------------
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies)
SELECT nextval('books_seq'), c.book_name, c.book_author, c.book_genre, c.no_of_copies
FROM (VALUES
    ('L1 — Python Crash Course',                 'Eric Matthes',      'Informatique / Programmation', 3),
    ('L2 — Une brève histoire du temps',         'Stephen Hawking',   'Science / Vulgarisation',      0),
    ('L3 — Harry Potter à l''école des sorciers','J.K. Rowling',      'Fantasy / Jeunesse',           0),
    ('L4 — Clean Code',                          'Robert C. Martin',  'Informatique',                 0),
    ('L5 — Effective Java',                      'Joshua Bloch',      'Informatique / Programmation', 0)
) AS c(book_name, book_author, book_genre, no_of_copies)
WHERE NOT EXISTS (SELECT 1 FROM books b WHERE b.book_name = c.book_name);

-- Les livres deja presents sont ramenes a l'etat canonique. L2 a L5 tombent a
-- zero, puisque leur unique exemplaire est sorti — c'est ce que lit RG-01 pour
-- juger un livre reservable.
UPDATE books b
SET book_author  = c.book_author,
    book_genre   = c.book_genre,
    no_of_copies = c.no_of_copies
FROM (VALUES
    ('L1 — Python Crash Course',                 'Eric Matthes',      'Informatique / Programmation', 3),
    ('L2 — Une brève histoire du temps',         'Stephen Hawking',   'Science / Vulgarisation',      0),
    ('L3 — Harry Potter à l''école des sorciers','J.K. Rowling',      'Fantasy / Jeunesse',           0),
    ('L4 — Clean Code',                          'Robert C. Martin',  'Informatique',                 0),
    ('L5 — Effective Java',                      'Joshua Bloch',      'Informatique / Programmation', 0)
) AS c(book_name, book_author, book_genre, no_of_copies)
WHERE b.book_name = c.book_name;

-- Les livres d'essai accumules au fil des manipulations, y compris les « L1 »
-- nus des jeux precedents. Leurs reservations et leurs emprunts viennent d'etre
-- effaces, plus rien ne les retient.
DELETE FROM books WHERE book_name NOT LIKE 'L1 —%'
                    AND book_name NOT LIKE 'L2 —%'
                    AND book_name NOT LIKE 'L3 —%'
                    AND book_name NOT LIKE 'L4 —%'
                    AND book_name NOT LIKE 'L5 —%';

-- ---------------------------------------------------------------------
-- 6. A3 detient L2, L3, L4 et L5
--
-- Un emprunt « en cours » se reconnait a return_date NULL — c'est ainsi que le
-- backend le lit. L'echeance a sept jours reproduit ce que pose
-- BorrowService#emprunter.
-- ---------------------------------------------------------------------
INSERT INTO borrow (book_id, user_id, issue_date, due_date, return_date)
SELECT b.book_id, u.user_id, now(), now() + interval '7 days', NULL
FROM books b, users u
WHERE b.book_name LIKE ANY (ARRAY['L2 —%', 'L3 —%', 'L4 —%', 'L5 —%'])
  AND u.username = 'A3';

-- ---------------------------------------------------------------------
-- 7. Reservations
--
-- A2 en porte trois : son quota RG-03 est atteint, une quatrieme demande sera
-- refusee en 409 devant le jury. A1 n'en porte qu'une, ce qui lui laisse de la
-- marge pour une creation en direct.
-- ---------------------------------------------------------------------
INSERT INTO reservation (book_id, user_id, date_reservation, date_expiration, statut)
SELECT b.book_id, u.user_id, now(), now() + interval '7 days', 'EN_ATTENTE'
FROM books b, users u
WHERE b.book_name LIKE 'L5 —%' AND u.username = 'A1';

INSERT INTO reservation (book_id, user_id, date_reservation, date_expiration, statut)
SELECT b.book_id, u.user_id, now(), now() + interval '7 days', 'EN_ATTENTE'
FROM books b, users u
WHERE b.book_name LIKE ANY (ARRAY['L2 —%', 'L3 —%', 'L4 —%']) AND u.username = 'A2';

COMMIT;

-- =====================================================================
-- Etat obtenu
-- =====================================================================
\echo ''
\echo '=== Comptes ==='
SELECT u.username, u.name, r.role_name AS role
FROM users u
LEFT JOIN user_role ur ON ur.user_id = u.user_id
LEFT JOIN role r ON r.role_id = ur.role_id
ORDER BY u.username;

\echo ''
\echo '=== Livres (reservable = aucun exemplaire en rayon) ==='
SELECT b.book_name AS livre,
       b.no_of_copies AS en_rayon,
       CASE WHEN b.no_of_copies > 0 THEN 'non (RG-01)' ELSE 'oui' END AS reservable,
       (SELECT count(*) FROM borrow e WHERE e.book_id = b.book_id AND e.return_date IS NULL) AS emprunts
FROM books b
ORDER BY b.book_name;

\echo ''
\echo '=== Emprunts en cours ==='
SELECT u.username AS emprunteur, b.book_name AS livre, e.due_date::date AS echeance
FROM borrow e
JOIN books b ON b.book_id = e.book_id
JOIN users u ON u.user_id = e.user_id
WHERE e.return_date IS NULL
ORDER BY b.book_name;

\echo ''
\echo '=== Reservations actives par adherent (RG-03 : trois au maximum) ==='
SELECT u.username AS adherent, count(*) AS actives
FROM reservation r
JOIN users u ON u.user_id = r.user_id
WHERE r.statut IN ('EN_ATTENTE', 'DISPONIBLE')
GROUP BY u.username
ORDER BY u.username;

\echo ''
\echo '=== Reservations ==='
SELECT u.username AS adherent, b.book_name AS livre, r.statut
FROM reservation r
JOIN books b ON b.book_id = r.book_id
JOIN users u ON u.user_id = r.user_id
ORDER BY u.username, b.book_name;
