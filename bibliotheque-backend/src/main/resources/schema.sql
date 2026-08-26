CREATE DATABASE IF NOT EXISTS `bibliotheque`
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE `bibliotheque`;

-- 2. Création ou mise à jour du compte utilisateur root avec le mot de passe 'mysql'
CREATE USER IF NOT EXISTS 'root'@'localhost' IDENTIFIED BY 'mysql';
ALTER USER 'root'@'localhost' IDENTIFIED BY 'mysql';
GRANT ALL PRIVILEGES ON `bibliotheque`.* TO 'root'@'localhost';
FLUSH PRIVILEGES;