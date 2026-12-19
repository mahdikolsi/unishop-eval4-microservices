-- UniShop v4 : une base et un utilisateur par microservice (« database per service »).
-- Chaque service ne peut accéder qu'à SA base : le couplage par la base de données est impossible.
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS catalogue_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS client_db    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS commande_db  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'uni_catalogue'@'%' IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'uni_client'@'%'    IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'uni_commande'@'%'  IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'uni_catalogue'@'localhost' IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'uni_client'@'localhost'    IDENTIFIED BY 'UniShop#2026';
CREATE USER IF NOT EXISTS 'uni_commande'@'localhost'  IDENTIFIED BY 'UniShop#2026';

GRANT ALL PRIVILEGES ON catalogue_db.* TO 'uni_catalogue'@'%', 'uni_catalogue'@'localhost';
GRANT ALL PRIVILEGES ON client_db.*    TO 'uni_client'@'%',    'uni_client'@'localhost';
GRANT ALL PRIVILEGES ON commande_db.*  TO 'uni_commande'@'%',  'uni_commande'@'localhost';
FLUSH PRIVILEGES;
