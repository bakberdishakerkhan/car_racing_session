package com.carracing.database;

import com.carracing.model.GameResult;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PlayerDAO — Data Access Object для работы с таблицами players и game_results.
 * Реализует операции CRUD + получение топ-игроков.
 *
 * Паттерн DAO изолирует SQL-код от бизнес-логики.
 */
public class PlayerDAO {

    private final DatabaseManager dbManager;

    public PlayerDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    // ── Игроки ───────────────────────────────────────────────────────────────

    /**
     * Создаёт нового игрока или возвращает ID существующего.
     *
     * @param username имя игрока
     * @return ID игрока или -1 при ошибке / недоступности БД
     */
    public int getOrCreatePlayer(String username) {
        if (!dbManager.isAvailable()) return -1;

        // Сначала ищем существующего
        String select = "SELECT id FROM players WHERE username = ?";
        try (PreparedStatement ps = dbManager.getConnection().prepareStatement(select)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("id");
        } catch (SQLException e) {
            System.err.println("[DAO] getOrCreatePlayer select: " + e.getMessage());
        }

        // Создаём нового
        String insert = "INSERT INTO players (username) VALUES (?)";
        try (PreparedStatement ps = dbManager.getConnection().prepareStatement(
                insert, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        } catch (SQLException e) {
            System.err.println("[DAO] getOrCreatePlayer insert: " + e.getMessage());
        }

        return -1;
    }

    // ── Результаты игры ──────────────────────────────────────────────────────

    /**
     * Сохраняет результат игры в таблицу game_results.
     * Триггер в БД автоматически обновит leaderboard.
     *
     * @param result объект результата
     * @return true при успехе
     */
    public boolean saveGameResult(GameResult result) {
        if (!dbManager.isAvailable()) {
            System.out.println("[DAO] DB unavailable — skip save");
            return false;
        }

        int playerId = getOrCreatePlayer(result.getUsername());
        if (playerId == -1) return false;

        String sql = "INSERT INTO game_results (player_id, score, duration, level) VALUES (?,?,?,?)";
        try (PreparedStatement ps = dbManager.getConnection().prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.setInt(2, result.getScore());
            ps.setInt(3, result.getDurationSec());
            ps.setInt(4, result.getLevel());
            ps.executeUpdate();
            System.out.println("[DAO] Saved game result for " + result.getUsername());
            return true;
        } catch (SQLException e) {
            System.err.println("[DAO] saveGameResult: " + e.getMessage());
            return false;
        }
    }

    // ── Таблица лидеров ──────────────────────────────────────────────────────

    /**
     * Возвращает топ-10 игроков из представления top_players.
     *
     * @return список GameResult (поле username + score заполнены)
     */
    public List<GameResult> getTopPlayers() {
        List<GameResult> list = new ArrayList<>();
        if (!dbManager.isAvailable()) return list;

        String sql = "SELECT username, best_score, updated_at FROM top_players LIMIT 10";
        try (Statement st = dbManager.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                GameResult r = new GameResult();
                r.setUsername(rs.getString("username"));
                r.setScore(rs.getInt("best_score"));
                Timestamp ts = rs.getTimestamp("updated_at");
                if (ts != null) r.setPlayedAt(ts.toLocalDateTime());
                list.add(r);
            }
        } catch (SQLException e) {
            System.err.println("[DAO] getTopPlayers: " + e.getMessage());
        }
        return list;
    }

    /**
     * Возвращает все результаты конкретного игрока.
     *
     * @param username имя игрока
     */
    public List<GameResult> getPlayerHistory(String username) {
        List<GameResult> list = new ArrayList<>();
        if (!dbManager.isAvailable()) return list;

        String sql = """
            SELECT gr.score, gr.duration, gr.level, gr.played_at
            FROM game_results gr
            JOIN players p ON p.id = gr.player_id
            WHERE p.username = ?
            ORDER BY gr.played_at DESC
            LIMIT 20
            """;
        try (PreparedStatement ps = dbManager.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                GameResult r = new GameResult(username,
                    rs.getInt("score"),
                    rs.getInt("duration"),
                    rs.getInt("level"));
                Timestamp ts = rs.getTimestamp("played_at");
                if (ts != null) r.setPlayedAt(ts.toLocalDateTime());
                list.add(r);
            }
        } catch (SQLException e) {
            System.err.println("[DAO] getPlayerHistory: " + e.getMessage());
        }
        return list;
    }
}
