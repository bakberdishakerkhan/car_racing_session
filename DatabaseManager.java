package com.carracing.database;

import com.carracing.utils.Constants;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DatabaseManager — синглтон-обёртка над JDBC-соединением к MySQL.
 * JDBC + MySQL (требование 6).
 *
 * Использование:
 *   Connection conn = DatabaseManager.getInstance().getConnection();
 */
public class DatabaseManager {

    private static DatabaseManager instance;
    private Connection connection;

    /** Приватный конструктор — Singleton. */
    private DatabaseManager() {
        connect();
    }

    /** Потокобезопасное получение единственного экземпляра. */
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    /** Устанавливает соединение с БД. */
    private void connect() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(
                Constants.DB_URL,
                Constants.DB_USER,
                Constants.DB_PASSWORD
            );
            System.out.println("[DB] Connected to MySQL: " + Constants.DB_URL);
        } catch (ClassNotFoundException e) {
            System.err.println("[DB] MySQL Driver not found: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("[DB] Connection failed: " + e.getMessage());
            // Игра работает без БД — не бросаем исключение дальше
        }
    }

    /**
     * Возвращает активное соединение.
     * Если соединение утеряно — пытается переподключиться.
     *
     * @return Connection или null если БД недоступна
     */
    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                System.out.println("[DB] Reconnecting...");
                connect();
            }
        } catch (SQLException e) {
            System.err.println("[DB] isClosed() check failed: " + e.getMessage());
        }
        return connection;
    }

    /** Проверка доступности БД. */
    public boolean isAvailable() {
        try {
            return connection != null && !connection.isClosed() && connection.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    /** Закрывает соединение при завершении приложения. */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DB] Connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error closing connection: " + e.getMessage());
        }
    }
}
