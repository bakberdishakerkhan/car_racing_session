package com.carracing.controller;

import com.carracing.model.*;
import com.carracing.network.GameClient;
import com.carracing.utils.Constants;
import com.carracing.utils.FileManager;
import com.carracing.utils.SoundManager;
import com.carracing.database.PlayerDAO;
import com.carracing.view.GamePanel;

import java.awt.geom.Rectangle2D;
import java.util.*;

/**
 * GameController — главный контроллер.
 * Поддерживает одиночный и мультиплеерный режимы.
 *
 * Потоки (требование 4):
 *   - game-loop-thread  : обновление логики + запрос repaint
 *   - enemy-thread      : движение врагов параллельно
 */
public class GameController {

    public enum GameState { MENU, WAITING_MP, PLAYING, PAUSED, GAME_OVER }
    public enum GameMode  { SINGLE, MULTIPLAYER }

    private volatile GameState state = GameState.MENU;
    private          GameMode  mode  = GameMode.SINGLE;

    // ── Модели ───────────────────────────────────────────────────────────────
    private PlayerCar        player;
    private final List<EnemyCar>  enemies   = new ArrayList<>();
    private final List<Obstacle>  obstacles = new ArrayList<>();
    private final List<Bonus>     bonuses   = new ArrayList<>();

    // ── Соперник (мультиплеер) ────────────────────────────────────────────────
    private volatile double  opponentX     = -999;
    private volatile double  opponentY     = -999;
    private volatile int     opponentScore = 0;
    private volatile boolean opponentDead  = false;
    private String           opponentName  = "";

    // ── Время и сложность ─────────────────────────────────────────────────────
    private long   startTimeMs;
    private long   elapsedSec;
    private int    difficultyLevel = 1;
    private double currentSpeed    = Constants.ENEMY_BASE_SPEED;

    // ── Таймеры спавна ────────────────────────────────────────────────────────
    private long lastEnemySpawn    = 0L;
    private long lastObstacleSpawn = 0L;
    private long lastBonusSpawn    = 0L;
    private long lastScoreTick     = 0L;

    // ── Игрок ─────────────────────────────────────────────────────────────────
    private String playerName = "Player1";

    // ── View ──────────────────────────────────────────────────────────────────
    private GamePanel gamePanel;

    // ── Потоки ────────────────────────────────────────────────────────────────
    private Thread          gameLoopThread;
    private Thread          enemyThread;
    private volatile boolean running = false;

    // ── DAO / Network ─────────────────────────────────────────────────────────
    private final PlayerDAO playerDAO = new PlayerDAO();
    private       GameClient client   = null;

    // ── Road animation ────────────────────────────────────────────────────────
    private double roadOffset = 0;

    // ── Итоговая таблица (мультиплеер) ────────────────────────────────────────
    private String mpResultMessage = "";

    public GameController() {
        player = new PlayerCar(Constants.PLAYER_START_X, Constants.PLAYER_START_Y);
    }

    // ── Публичный API ────────────────────────────────────────────────────────

    public void setGamePanel(GamePanel panel) { this.gamePanel = panel; }

    /** Одиночная игра. */
    public void startGame(String playerName) {
        this.playerName = playerName;
        this.mode       = GameMode.SINGLE;
        startInternal();
    }

    /**
     * Мультиплеер: подключиться к серверу и ждать старта.
     * Вызывается из MainMenuPanel после нажатия Join.
     */
    public void startMultiplayer(String playerName, GameClient gameClient) {
        System.out.println("[Controller] startMultiplayer: " + playerName);
        System.out.println("[Controller] Client gameStarted: " + gameClient.isGameStarted());
        System.out.println("[Controller] Client connected: " + gameClient.isConnected());

        this.playerName = playerName;
        this.mode       = GameMode.MULTIPLAYER;
        this.client     = gameClient;
        this.opponentDead = false;
        this.mpResultMessage = "";

        gameClient.setListener(new GameClient.MultiplayerAdapter() {
            @Override public void onNeedAuth() {
                System.out.println("[Controller] onNeedAuth");
            }

            @Override public void onWaiting() {
                System.out.println("[Controller] onWaiting - WAITING_MP");
                if (state != GameState.PLAYING) {
                    state = GameState.WAITING_MP;
                }
                if (gamePanel != null) gamePanel.repaint();
            }

            @Override public void onGameStart(String p1, String p2) {
                System.out.println("[Controller] onGameStart - STARTING GAME!");
                opponentName = gameClient.getOpponentName();
                System.out.println("[Controller] Opponent: " + opponentName);
                startInternal();
                if (gamePanel != null) gamePanel.repaint();
            }

            @Override public void onOpponentMove(double x, double y, int score) {
                opponentX     = x;
                opponentY     = y;
                opponentScore = score;
            }

            @Override public void onOpponentDead() {
                opponentDead = true;
                System.out.println("[Controller] Opponent crashed!");
            }

            @Override public void onScoreBoard(String p1, int s1, String p2, int s2) {
                mpResultMessage = buildResult(p1, s1, p2, s2);
                System.out.println("[Controller] ScoreBoard: " + mpResultMessage);
            }

            @Override public void onDisconnected() {
                opponentDead = true;
                System.out.println("[Controller] Opponent disconnected.");
            }

            @Override public void onRoomFull() {
                System.out.println("[Controller] Room full.");
            }
        });

        // Если игра уже начата на клиенте - запускаем сразу
        if (gameClient.isGameStarted()) {
            System.out.println("[Controller] Game already started on client, starting internal...");
            opponentName = gameClient.getOpponentName();
            System.out.println("[Controller] Opponent: " + opponentName);
            startInternal();
        } else {
            // Иначе отправляем JOIN и ждем
            gameClient.join(playerName);
            state = GameState.WAITING_MP;
            System.out.println("[Controller] Joined as: " + playerName + ", state: WAITING_MP");
        }
    }

    private String buildResult(String p1, int s1, String p2, int s2) {
        String winner = s1 > s2 ? p1 : (s2 > s1 ? p2 : "DRAW");
        return String.format("%s: %d pts\n%s: %d pts\n\nWinner: %s",
                p1, s1, p2, s2, s1 == s2 ? "DRAW!" : winner + "!");
    }

    private void startInternal() {
        System.out.println("[Controller] startInternal called. Old state: " + state);

        reset();
        state       = GameState.PLAYING;  // ✅ Меняем состояние ПЕРЕД запуском потоков
        startTimeMs = System.currentTimeMillis();
        lastScoreTick = startTimeMs;
        running     = true;

        System.out.println("[Controller] Starting game loops...");
        startGameLoopThread();
        startEnemyThread();

        System.out.println("[Controller] Game started [" + mode + "] for: " + playerName + ", state: " + state);
    }

    public void togglePause() {
        if (state == GameState.PLAYING)  state = GameState.PAUSED;
        else if (state == GameState.PAUSED) state = GameState.PLAYING;
    }

    public void gameOver() {
        if (state == GameState.GAME_OVER) return;
        state   = GameState.GAME_OVER;
        running = false;
        SoundManager.play("crash");

        int finalScore  = player.getScore();
        int durationSec = (int)((System.currentTimeMillis() - startTimeMs) / 1000);
        GameResult result = new GameResult(playerName, finalScore, durationSec, difficultyLevel);

        FileManager.saveResult(result);
        playerDAO.saveGameResult(result);

        // Мультиплеер: отправить финальный результат серверу
        if (mode == GameMode.MULTIPLAYER && client != null && client.isConnected()) {
            client.sendFinalScore(playerName, finalScore);
        }

        System.out.printf("[Controller] Game Over! Score=%d, Duration=%ds%n",
                finalScore, durationSec);
    }

    public void goToMenu() {
        running = false;
        state   = GameState.MENU;
        if (client != null && client.isConnected()) {
            client.disconnect();
            client = null;
        }
    }

    // ── Потоки ───────────────────────────────────────────────────────────────

    /** Поток 1 — игровой цикл 60 FPS. */
    private void startGameLoopThread() {
        gameLoopThread = new Thread(() -> {
            System.out.println("[Thread] Game loop started: " + Thread.currentThread().getName());
            int frameCount = 0;

            while (running) {
                long frameStart = System.currentTimeMillis();

                if (state == GameState.PLAYING) {
                    update();

                    // Отправляем позицию сопернику
                    if (mode == GameMode.MULTIPLAYER && client != null && client.isConnected()) {
                        frameCount++;
                        // Отправляем каждый 2-й кадр (30 раз в секунду)
                        if (frameCount % 2 == 0) {
                            client.sendPosition(player.getX(), player.getY(), player.getScore());
                            if (frameCount % 60 == 0) {  // Раз в секунду
                                System.out.println("[Controller] Sent position: " + player.getX() + ", " + player.getY());
                            }
                        }
                    }
                }

                if (gamePanel != null) {
                    gamePanel.repaint();
                }

                long elapsed = System.currentTimeMillis() - frameStart;
                long sleep   = Constants.FRAME_DELAY_MS - elapsed;
                if (sleep > 0) {
                    try { Thread.sleep(sleep); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
            }
            System.out.println("[Thread] Game loop stopped.");
        }, "game-loop-thread");
        gameLoopThread.setDaemon(true);
        gameLoopThread.start();
    }

    /** Поток 2 — движение врагов. */
    private void startEnemyThread() {
        enemyThread = new Thread(() -> {
            System.out.println("[Thread] Enemy thread: " + Thread.currentThread().getName());
            while (running) {
                if (state == GameState.PLAYING) {
                    synchronized (enemies) {
                        enemies.forEach(EnemyCar::move);
                    }
                }
                try { Thread.sleep(16); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            System.out.println("[Thread] Enemy thread stopped.");
        }, "enemy-thread");
        enemyThread.setDaemon(true);
        enemyThread.start();
    }

    // ── Игровая логика ────────────────────────────────────────────────────────

    private void update() {
        long now = System.currentTimeMillis();
        elapsedSec  = (now - startTimeMs) / 1000;
        roadOffset  = (roadOffset + currentSpeed) % 40;

        player.move();
        synchronized (obstacles) { obstacles.forEach(Obstacle::move); }
        synchronized (bonuses)   { bonuses.forEach(Bonus::move); }

        // Сложность
        int newLevel = 1 + (int)(elapsedSec / Constants.DIFFICULTY_INTERVAL_SEC);
        if (newLevel > difficultyLevel) {
            difficultyLevel = newLevel;
            currentSpeed   += Constants.DIFFICULTY_SPEED_INCREMENT;
        }

        // Очки за выживание
        if (now - lastScoreTick >= 1000) {
            player.addScore(Constants.SCORE_PER_SECOND);
            lastScoreTick = now;
        }

        // Спавн
        if (now - lastEnemySpawn    > Constants.ENEMY_SPAWN_MS)    { spawnEnemy();    lastEnemySpawn    = now; }
        if (now - lastObstacleSpawn > Constants.OBSTACLE_SPAWN_MS) { spawnObstacle(); lastObstacleSpawn = now; }
        if (now - lastBonusSpawn    > Constants.BONUS_SPAWN_MS)    { spawnBonus();    lastBonusSpawn    = now; }

        checkCollisions();
        cleanupOffScreen();
    }

    private void spawnEnemy() {
        synchronized (enemies) {
            if (enemies.size() < Constants.MAX_ENEMIES)
                enemies.add(new EnemyCar(currentSpeed));
        }
    }

    private void spawnObstacle() {
        synchronized (obstacles) {
            if (obstacles.size() < Constants.MAX_OBSTACLES)
                obstacles.add(new Obstacle(currentSpeed));
        }
    }

    private void spawnBonus() {
        synchronized (bonuses) { bonuses.add(new Bonus(currentSpeed)); }
    }

    private void checkCollisions() {
        Rectangle2D pb = player.getBounds();

        synchronized (enemies) {
            for (EnemyCar e : enemies) {
                if (e.isAlive() && pb.intersects(e.getBounds())) { gameOver(); return; }
            }
        }
        synchronized (obstacles) {
            for (Obstacle o : obstacles) {
                if (pb.intersects(o.getBounds())) { gameOver(); return; }
            }
        }
        synchronized (bonuses) {
            for (Bonus b : bonuses) {
                if (!b.isCollected() && pb.intersects(b.getBounds())) {
                    b.collect();
                    player.addScore(b.getScoreValue());
                    SoundManager.play("bonus");
                }
            }
        }
    }

    private void cleanupOffScreen() {
        synchronized (enemies) {
            Iterator<EnemyCar> it = enemies.iterator();
            while (it.hasNext()) {
                EnemyCar e = it.next();
                if (e.isOffScreen()) {
                    if (!e.isScored()) { player.addScore(Constants.SCORE_PER_ENEMY); e.setScored(true); }
                    it.remove();
                }
            }
        }
        synchronized (obstacles) { obstacles.removeIf(Obstacle::isOffScreen); }
        synchronized (bonuses)   { bonuses.removeIf(b -> b.isOffScreen() || b.isCollected()); }
    }

    private void reset() {
        player.reset();
        synchronized (enemies)   { enemies.clear(); }
        synchronized (obstacles) { obstacles.clear(); }
        synchronized (bonuses)   { bonuses.clear(); }
        currentSpeed    = Constants.ENEMY_BASE_SPEED;
        difficultyLevel = 1;
        roadOffset      = 0;
        elapsedSec      = 0;
        lastEnemySpawn = lastObstacleSpawn = lastBonusSpawn = 0;
        opponentX = opponentY = -999;
        opponentDead = false;
    }

    // ── Геттеры ───────────────────────────────────────────────────────────────

    public GameState      getState()          { return state; }
    public GameMode       getMode()           { return mode; }
    public PlayerCar      getPlayer()         { return player; }
    public List<EnemyCar> getEnemies()        { return enemies; }
    public List<Obstacle> getObstacles()      { return obstacles; }
    public List<Bonus>    getBonuses()        { return bonuses; }
    public long           getElapsedSec()     { return elapsedSec; }
    public int            getDiffLevel()      { return difficultyLevel; }
    public double         getRoadOffset()     { return roadOffset; }
    public String         getPlayerName()     { return playerName; }

    public double  getOpponentX()         { return opponentX; }
    public double  getOpponentY()         { return opponentY; }
    public int     getOpponentScore()     { return opponentScore; }
    public boolean isOpponentDead()       { return opponentDead; }
    public String  getOpponentName()      { return opponentName; }
    public String  getMpResultMessage()   { return mpResultMessage; }
    public boolean isMpMode()            { return mode == GameMode.MULTIPLAYER; }
}
