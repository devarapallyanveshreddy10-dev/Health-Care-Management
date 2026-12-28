-- Run once as a local MySQL administrator. Keep any private edits outside Git.
-- MYSQL prints the generated password once. Use it for DB_PASSWORD.
CREATE DATABASE IF NOT EXISTS caredesk CHARACTER SET utf8mb4;
CREATE USER 'care'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT ALL PRIVILEGES ON caredesk.* TO 'care'@'localhost';
-- Optional separate schema for integration tests
CREATE DATABASE IF NOT EXISTS caredesk_test CHARACTER SET utf8mb4;
GRANT ALL PRIVILEGES ON caredesk_test.* TO 'care'@'localhost';
