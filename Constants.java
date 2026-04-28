package com.carracing.utils;

/**
 * Константы проекта — единое место для всех магических чисел и строк.
 * Используй эти значения везде вместо хардкода.
 */
public final class Constants {

    // ── Размеры окна ────────────────────────────────────────────────────────
    public static final int WINDOW_WIDTH  = 800;
    public static final int WINDOW_HEIGHT = 600;
    public static final String WINDOW_TITLE = "Car Racing Game";

    // ── Игровой цикл ────────────────────────────────────────────────────────
    /** Целевая частота кадров (60 FPS). */
    public static final int TARGET_FPS = 60;
    /** Задержка между кадрами в миллисекундах. */
    public static final long FRAME_DELAY_MS = 1000L / TARGET_FPS;

    // ── Размеры дороги ───────────────────────────────────────────────────────
    public static final int ROAD_LEFT   = 150;
    public static final int ROAD_RIGHT  = 650;
    public static final int ROAD_WIDTH  = ROAD_RIGHT - ROAD_LEFT;
    /** Количество полос движения. */
    public static final int LANE_COUNT  = 3;
    public static final int LANE_WIDTH  = ROAD_WIDTH / LANE_COUNT;

    // ── Машина игрока ───────────────────────────────────────────────────────
    public static final int   PLAYER_CAR_WIDTH   = 40;
    public static final int   PLAYER_CAR_HEIGHT  = 70;
    public static final double PLAYER_SPEED      = 5.0;
    public static final int   PLAYER_START_X     = WINDOW_WIDTH / 2 - PLAYER_CAR_WIDTH / 2;
    public static final int   PLAYER_START_Y     = WINDOW_HEIGHT - 120;

    // ── Вражеские машины ────────────────────────────────────────────────────
    public static final int    ENEMY_CAR_WIDTH   = 40;
    public static final int    ENEMY_CAR_HEIGHT  = 70;
    public static final double ENEMY_BASE_SPEED  = 3.0;
    public static final int    MAX_ENEMIES       = 5;
    /** Интервал (мс) между спавном новых врагов. */
    public static final long   ENEMY_SPAWN_MS    = 2000L;

    // ── Препятствия ─────────────────────────────────────────────────────────
    public static final int   OBSTACLE_WIDTH  = 40;
    public static final int   OBSTACLE_HEIGHT = 40;
    public static final int   OBSTACLE_SIZE   = 40; // alias used by Obstacle
    public static final int   MAX_OBSTACLES   = 3;
    public static final long  OBSTACLE_SPAWN_MS = 3000L;

    // ── Бонусы ──────────────────────────────────────────────────────────────
    public static final int  BONUS_SIZE     = 30;
    public static final int  BONUS_SCORE    = 50;
    public static final long BONUS_SPAWN_MS = 5000L;

    // ── Очки ────────────────────────────────────────────────────────────────
    /** Очки за каждую секунду выживания. */
    public static final int SCORE_PER_SECOND   = 10;
    /** Очки за обгон врага. */
    public static final int SCORE_PER_ENEMY    = 20;

    // ── Сложность ───────────────────────────────────────────────────────────
    /** Каждые N секунд скорость возрастает. */
    public static final int DIFFICULTY_INTERVAL_SEC = 10;
    public static final double DIFFICULTY_SPEED_INCREMENT = 0.5;

    // ── Сеть ────────────────────────────────────────────────────────────────
    public static final int    SERVER_PORT    = 12345;
    public static final String SERVER_HOST    = "localhost";

    // ── База данных ─────────────────────────────────────────────────────────
    public static final String DB_URL      = "jdbc:mysql://localhost:3306/car_racing?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    public static final String DB_USER     = "root";
    public static final String DB_PASSWORD = "Mpv368Rdy"; // поменяй на свой пароль

    // ── Файлы ───────────────────────────────────────────────────────────────
    public static final String SCORES_FILE = "scores.txt";

    // ── Цвета (RGB) ─────────────────────────────────────────────────────────
    public static final int COLOR_ROAD_BG   = 0x2C2C2C;
    public static final int COLOR_ROAD_MARK = 0xFFFFFF;
    public static final int COLOR_GRASS     = 0x4CAF50;
    public static final int COLOR_PLAYER    = 0x2196F3;
    public static final int COLOR_ENEMY     = 0xF44336;
    public static final int COLOR_OBSTACLE  = 0xFF9800;
    public static final int COLOR_BONUS     = 0xFFEB3B;

    // ── Приватный конструктор — утилитный класс не инстанциируется ───────────
    private Constants() {
        throw new UnsupportedOperationException("Constants is a utility class");
    }
}
