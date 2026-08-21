-- PostgreSQL version - Création de la base de données
-- PostgreSQL crée automatiquement la base définie dans docker-compose.yml

-- Créer les tables (exemple)
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS books (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    author VARCHAR(255) NOT NULL,
    isbn VARCHAR(20) UNIQUE,
    publication_year INTEGER,
    available BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS loans (
    id BIGSERIAL PRIMARY KEY,
    book_id BIGINT REFERENCES books(id),
    user_id BIGINT REFERENCES users(id),
    loan_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    return_date TIMESTAMP,
    returned BOOLEAN DEFAULT FALSE
);

-- Ajouter un utilisateur admin par défaut (mot de passe: admin123)
-- Le mot de passe doit être hashé avec BCrypt
-- admin123 hashé avec BCrypt: $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EHs
INSERT INTO users (username, password, email, role) 
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EHs', 'admin@bibliotheque.com', 'ADMIN')
ON CONFLICT (username) DO NOTHING;

-- Ajouter un utilisateur test
INSERT INTO users (username, password, email, role) 
VALUES ('user', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EHs', 'user@bibliotheque.com', 'USER')
ON CONFLICT (username) DO NOTHING;

-- Ajouter des livres de test
INSERT INTO books (title, author, isbn, publication_year, available) VALUES
('Le Petit Prince', 'Antoine de Saint-Exupéry', '978-2070612758', 1943, TRUE),
('1984', 'George Orwell', '978-0451524935', 1949, TRUE),
('L''Étranger', 'Albert Camus', '978-2070360024', 1942, TRUE),
('Le Meilleur des mondes', 'Aldous Huxley', '978-0060850524', 1932, TRUE),
('La Peste', 'Albert Camus', '978-2070360420', 1947, TRUE)
ON CONFLICT (isbn) DO NOTHING;

-- Afficher un message de confirmation
DO $$
BEGIN
    RAISE NOTICE 'Base de données PostgreSQL initialisée avec succès !';
END $$;