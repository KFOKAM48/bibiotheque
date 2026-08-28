-- La base PostgreSQL "bibliotheque" est créée par l'image Docker.
-- Le schéma est géré par Hibernate avec spring.jpa.hibernate.ddl-auto=update.
-- Le jeu L1-L5/A1-A3 est créé de manière idempotente par DataInitializer.
-- Aucun schéma parallèle n'est créé ici afin de conserver la nomenclature
-- des entités existantes : Books, Users, Borrow et Reservation.

DO $$
BEGIN
    RAISE NOTICE 'Base PostgreSQL bibliotheque prête pour l’application.';
END $$;
