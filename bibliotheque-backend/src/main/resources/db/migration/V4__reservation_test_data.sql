-- V4 : données de test pour les réservations.
-- Dataset exact conforme au PDF de l'épreuve.
--
-- L1  → Disponible (no_of_copies=3, aucun emprunt)
-- L2  → Emprunté par A3, non rendu
-- L3  → Emprunté par A3, non rendu
-- L4  → Emprunté par A3, non rendu
-- L5  → Emprunté par A3, non rendu
--
-- A1 (user 2 = marie)  → Réservataire principal
-- A2 (user 3 = paul)   → Celui qui saturera son quota (3 réservations actives)
-- A3 (user 4 = sophie) → L'emprunteur : détient L2, L3, L4, L5

-- 1. L1 : Disponible — aucun emprunt en cours, copies > 0
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies) VALUES
    (7,  'L1', 'Auteur L1', 'Test', 3);

-- 2. L2-L5 : Tous empruntés et non rendus par A3 (sophie, user_id=4)
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies) VALUES
    (8,  'L2', 'Auteur L2', 'Test', 0),
    (9,  'L3', 'Auteur L3', 'Test', 0),
    (10, 'L4', 'Auteur L4', 'Test', 0),
    (11, 'L5', 'Auteur L5', 'Test', 0);

-- 3. Emprunts en cours pour A3 sur L2, L3, L4, L5 (non rendus)
INSERT INTO borrow (book_id, user_id, issue_date, due_date, return_date) VALUES
    (8,  4, CURRENT_DATE, CURRENT_DATE + INTERVAL '7 days', NULL),
    (9,  4, CURRENT_DATE, CURRENT_DATE + INTERVAL '7 days', NULL),
    (10, 4, CURRENT_DATE, CURRENT_DATE + INTERVAL '7 days', NULL),
    (11, 4, CURRENT_DATE, CURRENT_DATE + INTERVAL '7 days', NULL);

-- 4. A2 (paul, user_id=3) : 3 réservations actives pour saturer son quota (RG-03)
INSERT INTO reservation (book_id, user_id, date_reservation, date_expiration, statut) VALUES
    (8,  3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '7 days', 'EN_ATTENTE'),
    (9,  3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '7 days', 'EN_ATTENTE'),
    (10, 3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '7 days', 'EN_ATTENTE');

-- 5. Avancer la séquence Hibernate
SELECT setval('hibernate_sequence', 200, true);
