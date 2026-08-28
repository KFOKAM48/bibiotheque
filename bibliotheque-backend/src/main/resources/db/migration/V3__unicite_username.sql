-- Unicite de l'identifiant de connexion.
--
-- Jusqu'ici rien n'empechait deux comptes de porter le meme `username`, ni en
-- base ni dans AdminController. Le doublon ne se voit pas a la creation, qui
-- repond 200 : il se manifeste a la connexion suivante.
--
-- UsersRepository.findByUsername renvoie un Optional. Sur deux lignes, Spring
-- Data leve IncorrectResultSizeDataAccessException ; DaoAuthenticationProvider
-- l'emballe en InternalAuthenticationServiceException, qui est une
-- AuthenticationException, et le filtre de securite la traduit donc en 401.
-- Symptome final : « mot de passe refuse » sur un compte dont le mot de passe
-- est pourtant bon, et aucune trace exploitable cote client. Le compte
-- administrateur est aussi exposé que les autres.
--
-- La contrainte ci-dessous est le garde-fou qui fait foi ; le controle
-- equivalent dans AdminController n'existe que pour rendre un 409 explicite
-- plutot qu'une violation de contrainte en 500.

-- NOT NULL d'abord : PostgreSQL ne considere pas deux NULL comme egaux, une
-- contrainte UNIQUE seule laisserait donc passer autant de comptes sans
-- identifiant que voulu.
ALTER TABLE users ALTER COLUMN username SET NOT NULL;

-- Echoue volontairement si la base contient deja des doublons : mieux vaut un
-- demarrage refuse, avec le nom de la contrainte dans le journal, qu'un schema
-- ou la contrainte est silencieusement absente. Le cas echeant, lister les
-- doublons avec
--     SELECT username, count(*) FROM users GROUP BY username HAVING count(*) > 1;
-- puis supprimer les comptes en trop (et leurs lignes user_role) avant de
-- relancer la migration.
ALTER TABLE users ADD CONSTRAINT uk_users_username UNIQUE (username);
