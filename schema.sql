-- =============================================================
-- Car Racing Game — Database Schema
-- =============================================================
-- Запустить: mysql -u root -p < schema.sql
-- =============================================================

CREATE DATABASE IF NOT EXISTS car_racing
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE car_racing;

-- Таблица игроков
CREATE TABLE IF NOT EXISTS players (
    id         INT          AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL UNIQUE,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- Таблица результатов игры
CREATE TABLE IF NOT EXISTS game_results (
    id         INT          AUTO_INCREMENT PRIMARY KEY,
    player_id  INT          NOT NULL,
    score      INT          NOT NULL DEFAULT 0,
    duration   INT          NOT NULL DEFAULT 0,  -- секунды
    level      INT          NOT NULL DEFAULT 1,
    played_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_player
        FOREIGN KEY (player_id) REFERENCES players(id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Таблица глобальной таблицы лидеров (кэш)
CREATE TABLE IF NOT EXISTS leaderboard (
    id         INT          AUTO_INCREMENT PRIMARY KEY,
    player_id  INT          NOT NULL UNIQUE,
    best_score INT          NOT NULL DEFAULT 0,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_lb_player
        FOREIGN KEY (player_id) REFERENCES players(id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Представление: топ-10 игроков
CREATE OR REPLACE VIEW top_players AS
    SELECT
        p.username,
        lb.best_score,
        lb.updated_at
    FROM leaderboard lb
    JOIN players p ON p.id = lb.player_id
    ORDER BY lb.best_score DESC
    LIMIT 10;

-- Триггер: обновляет leaderboard после новой игры
DELIMITER $$
CREATE TRIGGER IF NOT EXISTS after_result_insert
AFTER INSERT ON game_results
FOR EACH ROW
BEGIN
    INSERT INTO leaderboard (player_id, best_score)
    VALUES (NEW.player_id, NEW.score)
    ON DUPLICATE KEY UPDATE
        best_score = IF(NEW.score > best_score, NEW.score, best_score);
END$$
DELIMITER ;

-- Тестовые данные
INSERT IGNORE INTO players (username) VALUES
    ('Player1'), ('SpeedKing'), ('RoadRunner');
