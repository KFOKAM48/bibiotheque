-- Integrite referentielle de la table `borrow`.
--
-- `borrow` etait la seule table du schema sans cle etrangere : ses colonnes
-- book_id et user_id n'etaient que des entiers libres. Trois consequences,
-- toutes silencieuses :
--
--   1. un emprunt pouvait citer un livre ou un adherent inexistant, et rien
--      n'echouait avant la lecture — BorrowController repondait alors 404 sur
--      un emprunt pourtant bien enregistre ;
--   2. supprimer un adherent laissait ses emprunts derriere lui, rattaches a un
--      identifiant que la base allait tot ou tard reattribuer a quelqu'un
--      d'autre ;
--   3. les colonnes acceptaient NULL, alors qu'un emprunt sans livre ni
--      emprunteur ne veut rien dire.
--
-- La migration nettoie d'abord ce que les contraintes refuseraient, puis les
-- pose. Sur une base saine, les DELETE ci-dessous ne touchent aucune ligne.

-- Lignes inexploitables : ni le livre ni l'adherent ne sont identifiables.
DELETE FROM borrow WHERE book_id IS NULL OR user_id IS NULL;

-- Lignes orphelines : l'identifiant cite ne correspond a aucune ligne.
DELETE FROM borrow b
WHERE NOT EXISTS (SELECT 1 FROM books k WHERE k.book_id = b.book_id)
   OR NOT EXISTS (SELECT 1 FROM users u WHERE u.user_id = b.user_id);

ALTER TABLE borrow ALTER COLUMN book_id SET NOT NULL;
ALTER TABLE borrow ALTER COLUMN user_id SET NOT NULL;

-- Pas d'ON DELETE CASCADE : la suppression d'un livre ou d'un compte passe par
-- l'API, qui refuse tant qu'un emprunt est en cours et ne retire l'historique
-- clos qu'apres cette verification. Une cascade en base court-circuiterait la
-- regle metier et effacerait des emprunts actifs sans le dire.
ALTER TABLE borrow ADD CONSTRAINT fk_borrow_book
    FOREIGN KEY (book_id) REFERENCES books (book_id);
ALTER TABLE borrow ADD CONSTRAINT fk_borrow_user
    FOREIGN KEY (user_id) REFERENCES users (user_id);

-- Les deux consultations les plus frequentes de l'API — « les emprunts de cet
-- adherent » et « l'historique de ce livre » — balayaient toute la table.
CREATE INDEX idx_borrow_user ON borrow (user_id);
CREATE INDEX idx_borrow_book ON borrow (book_id);

-- Meme raison cote reservations : la file d'attente d'un livre et la liste d'un
-- adherent sont lues a chaque retour et a chaque creation.
CREATE INDEX idx_reservation_user ON reservation (user_id);
CREATE INDEX idx_reservation_book ON reservation (book_id);
CREATE INDEX idx_reservation_statut ON reservation (statut);
