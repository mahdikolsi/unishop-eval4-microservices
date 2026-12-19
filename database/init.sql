-- UniShop v4 : une base et un utilisateur par microservice (« database per service »).
-- Chaque service ne peut accéder qu'à SA base : le couplage par la base de données est impossible.
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS catalogue_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS client_db    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS commande_db  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'catalogue_user'@'%' IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'client_user'@'%'    IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'commande_user'@'%'  IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'catalogue_user'@'localhost' IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'client_user'@'localhost'    IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'commande_user'@'localhost'  IDENTIFIED BY 'UniShop#2026';

GRANT ALL PRIVILEGES ON catalogue_db.* TO 'catalogue_user'@'%', 'catalogue_user'@'localhost';
GRANT ALL PRIVILEGES ON client_db.*    TO 'client_user'@'%',    'client_user'@'localhost';
GRANT ALL PRIVILEGES ON commande_db.*  TO 'commande_user'@'%',  'commande_user'@'localhost';
FLUSH PRIVILEGES;
