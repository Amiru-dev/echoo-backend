-- Echoo backend database schema (structure only, no data).
-- Usage: mysql -u root -p < db/schema.sql

CREATE DATABASE IF NOT EXISTS `echoo`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE `echoo`;

-- Accounts. Sign-in is by (country_code, contact_no); there are no passwords.
CREATE TABLE IF NOT EXISTS `user` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime DEFAULT NULL,
  `updated_at` datetime DEFAULT NULL,
  `contact_no` varchar(45) NOT NULL,
  `country_code` varchar(5) NOT NULL,
  `first_name` varchar(45) NOT NULL,
  `last_name` varchar(45) NOT NULL,
  `status` varchar(45) NOT NULL DEFAULT 'ONLINE',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_contact_no` (`contact_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- One-to-one chat messages.
CREATE TABLE IF NOT EXISTS `chat` (
  `id` int NOT NULL AUTO_INCREMENT,
  `created_at` datetime DEFAULT NULL,
  `updated_at` datetime DEFAULT NULL,
  `files` longtext NOT NULL,
  `message` longtext NOT NULL,
  `status` varchar(30) DEFAULT NULL,
  `from_user` int DEFAULT NULL,
  `to_user` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_chat_from_user` (`from_user`),
  KEY `idx_chat_to_user` (`to_user`),
  CONSTRAINT `fk_chat_from_user` FOREIGN KEY (`from_user`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_chat_to_user` FOREIGN KEY (`to_user`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Per-user contact entries (display name + status for each friend).
CREATE TABLE IF NOT EXISTS `friend_list` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_status` varchar(30) DEFAULT NULL,
  `friend_id` int DEFAULT NULL,
  `user_id` int DEFAULT NULL,
  `display_name` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_friend_list_friend_id` (`friend_id`),
  KEY `idx_friend_list_user_id` (`user_id`),
  CONSTRAINT `fk_friend_list_friend_id` FOREIGN KEY (`friend_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_friend_list_user_id` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
