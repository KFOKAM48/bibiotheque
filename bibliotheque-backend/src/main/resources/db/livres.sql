-- ============================================================
-- livres.sql
-- Jeu de données pour tester le module Réservation
-- Table : books (générée par Hibernate depuis l'entité Books)
--
-- On n'insère pas book_id : il est auto-généré (GenerationType.AUTO),
-- laisser Postgres/Hibernate l'attribuer évite tout conflit de séquence.
--
-- Après exécution :
--   L1              -> disponible (3 exemplaires, aucun emprunt)
--   L2, L3, L4, L5  -> 1 exemplaire chacun, pas encore empruntés ici
--                      (l'emprunt par A3, qui les fera passer à 0
--                       copie, se fait via POST /borrow, pas en SQL,
--                       pour que la table Borrow soit aussi remplie)
-- ============================================================

INSERT INTO books (book_name, book_author, book_genre, no_of_copies) VALUES
    ('L1', 'Auteur L1', 'Roman', 3),
    ('L2', 'Auteur L2', 'Roman', 1),
    ('L3', 'Auteur L3', 'Roman', 1),
    ('L4', 'Auteur L4', 'Roman', 1),
    ('L5', 'Auteur L5', 'Roman', 1);