package com.carracing.view;

import com.carracing.controller.GameController;
import com.carracing.controller.InputHandler;
import com.carracing.network.*;
import com.carracing.utils.Constants;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * MainFrame — главное окно приложения.
 * Поддерживает: Menu → Lobby → Game / Game Over / Leaderboard.
 */
public class MainFrame extends JFrame {

    private static final String CARD_MENU        = "MENU";
    private static final String CARD_GAME        = "GAME";
    private static final String CARD_GAME_OVER   = "GAME_OVER";
    private static final String CARD_LEADERBOARD = "LEADERBOARD";
    private static final String CARD_LOBBY       = "LOBBY";

    private final CardLayout     cardLayout;
    private final JPanel         cardPanel;
    private final GameController controller;
    private final GamePanel      gamePanel;
    private final GameOverPanel  gameOverPanel;

    private String     lastPlayerName = "Player1";
    private GameClient lastClient     = null;


    private static final String CARD_WAITING_ROOM = "WAITING_ROOM";
    private WaitingRoomPanel waitingRoomPanel;


    public MainFrame() {
        super(Constants.WINDOW_TITLE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        controller   = new GameController();
        cardLayout   = new CardLayout();
        cardPanel    = new JPanel(cardLayout);
        cardPanel.setBackground(Color.BLACK);

        MainMenuPanel    menuPanel = new MainMenuPanel(controller, this);
        gamePanel                 = new GamePanel(controller);
        gameOverPanel             = new GameOverPanel(this);
        LeaderboardPanel lbPanel  = new LeaderboardPanel(this);

        controller.setGamePanel(gamePanel);
        gamePanel.addKeyListener(new InputHandler(controller));

        cardPanel.add(menuPanel,    CARD_MENU);
        cardPanel.add(gamePanel,    CARD_GAME);
        cardPanel.add(gameOverPanel, CARD_GAME_OVER);
        cardPanel.add(lbPanel,      CARD_LEADERBOARD);
        // Лобби добавляется динамически

        add(cardPanel);
        pack();
        setLocationRelativeTo(null);
        startStateWatcher();
        showMenu();
        setVisible(true);
    }

    // ── Навигация ─────────────────────────────────────────────────────────────

    public void showMenu() {
        controller.goToMenu();
        lastClient = null;
        cardLayout.show(cardPanel, CARD_MENU);
    }

    public void showGame(String playerName) {
        lastPlayerName = playerName;
        lastClient     = null;
        controller.startGame(playerName);
        cardLayout.show(cardPanel, CARD_GAME);
        gamePanel.requestFocusInWindow();
    }

    public void showMultiplayerGame(String playerName, GameClient client) {
        lastPlayerName = playerName;
        lastClient     = client;
        controller.startMultiplayer(playerName, client);
        cardLayout.show(cardPanel, CARD_GAME);
        gamePanel.requestFocusInWindow();
    }



    public void retryGame() { showGame(lastPlayerName); }

    public void showGameOver() {
        int  score    = controller.getPlayer().getScore();
        long duration = controller.getElapsedSec();
        gameOverPanel.update(score, duration, controller.getMpResultMessage());
        cardLayout.show(cardPanel, CARD_GAME_OVER);
    }

    public void showLeaderboard() {
        Component old = findCard(CARD_LEADERBOARD);
        if (old != null) cardPanel.remove(old);
        LeaderboardPanel lb = new LeaderboardPanel(this);
        cardPanel.add(lb, CARD_LEADERBOARD);
        cardLayout.show(cardPanel, CARD_LEADERBOARD);
    }

    /** Показать панель лобби. */
    public void showLobby(String playerName, LobbyClient lobbyClient) {
        lastPlayerName = playerName;
        // Пересоздаём лобби-панель со свежими данными
        Component old = findCard(CARD_LOBBY);
        if (old != null) cardPanel.remove(old);
        LobbyPanel lobby = new LobbyPanel(this, playerName, lobbyClient);
        cardPanel.add(lobby, CARD_LOBBY);
        cardLayout.show(cardPanel, CARD_LOBBY);
    }



    public void showHostWaitingRoom(String playerName, String roomName,
                                    String password, int gamePort,
                                    LobbyClient lobbyClient, GameServer gameServer,
                                    GameClient hostClient, String roomId) {
        System.out.println("[MainFrame] showHostWaitingRoom");
        WaitingRoomPanel panel = new WaitingRoomPanel(this, playerName, roomName,
                password, gamePort, lobbyClient,
                gameServer, hostClient, roomId);
        showWaitingRoomPanel(panel);
    }

    public void showClientWaitingRoom(String playerName, String roomName,
                                      boolean hasPassword, GameClient client) {
        System.out.println("[MainFrame] showClientWaitingRoom");
        WaitingRoomPanel panel = new WaitingRoomPanel(this, playerName, roomName,
                hasPassword, client);
        showWaitingRoomPanel(panel);
    }

    private void showWaitingRoomPanel(WaitingRoomPanel panel) {
        System.out.println("[MainFrame] showWaitingRoomPanel");
        Component old = findCard(CARD_WAITING_ROOM);
        if (old != null) cardPanel.remove(old);

        cardPanel.add(panel, CARD_WAITING_ROOM);
        cardLayout.show(cardPanel, CARD_WAITING_ROOM);
    }

    public void startGameFromWaiting(GameClient client, String playerName, String password) {
        System.out.println("[MainFrame] startGameFromWaiting: " + playerName);

        lastPlayerName = playerName;
        lastClient = client;

        // ✅ Сначала переключаем панель
        cardLayout.show(cardPanel, CARD_GAME);
        gamePanel.requestFocusInWindow();

        // ✅ Потом запускаем контроллер (он получит onGameStart сразу)
        controller.startMultiplayer(playerName, client);

        System.out.println("[MainFrame] Game panel shown, controller state: " + controller.getState());
    }

    /**
     * Создать комнату: запустить GameServer + зарегистрировать в лобби + войти как хост.
     */
    /**
     * Создать комнату: запустить GameServer + зарегистрировать в лобби + войти как хост.
     */
    public void createAndHostRoom(String playerName, String roomName,
                                  String password, int gamePort,
                                  LobbyClient lobbyClient) {
        lastPlayerName = playerName;

        new Thread(() -> {
            GameServer server = new GameServer(gamePort, password);
            Thread serverThread = new Thread(server::start, "game-server-" + gamePort);
            serverThread.setDaemon(true);
            serverThread.start();

            try { Thread.sleep(700); } catch (InterruptedException ignored) {}

            String localIp = getLocalIp();
            boolean hasPw  = !password.isEmpty();

            String roomId = lobbyClient.registerRoom(
                    roomName, playerName, localIp, gamePort, hasPw);

            if (roomId == null) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this,
                                "Could not register room in lobby.\nCheck lobby server connection.",
                                "Error", JOptionPane.ERROR_MESSAGE));
                return;
            }

            System.out.println("[MainFrame] Room registered: " + roomId);

            GameClient client = new GameClient("127.0.0.1", gamePort);
            boolean ok = client.connect();

            final GameServer finalServer = server;
            final GameClient finalClient = client;
            final String finalRoomId = roomId;

            SwingUtilities.invokeLater(() -> {
                if (!ok) {
                    JOptionPane.showMessageDialog(this,
                            "Failed to connect to own server!", "Error",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // ✅ ЗАПУСКАЕМ HEARTBEAT ДЛЯ ЛОББИ
                startHeartbeat(lobbyClient, finalRoomId);

                // Показываем WaitingRoom для ХОСТА
                showHostWaitingRoom(playerName, roomName, password, gamePort,
                        lobbyClient, finalServer, finalClient, finalRoomId);
            });
        }, "create-room-thread").start();
    }

    /** Периодически отправляет heartbeat, чтобы комната оставалась в лобби. */
    private void startHeartbeat(LobbyClient lobby, String roomId) {
        // Используем javax.swing.Timer (не java.util.Timer!)
        javax.swing.Timer t = new javax.swing.Timer(10_000, e -> {
            // Запускаем в отдельном потоке чтобы не блокировать UI
            new Thread(() -> {
                boolean alive = lobby.sendHeartbeat(roomId);
                if (!alive) {
                    System.out.println("[Heartbeat] FAILED for room: " + roomId);
                } else {
                    System.out.println("[Heartbeat] OK for room: " + roomId);
                }
            }, "heartbeat-thread").start();
        });
        t.setRepeats(true);
        t.start();
        System.out.println("[Heartbeat] Started for room: " + roomId);
    }

    /** Получить локальный IP для регистрации в лобби. */
    private String getLocalIp() {
        try {
            java.net.DatagramSocket s = new java.net.DatagramSocket();
            s.connect(java.net.InetAddress.getByName("8.8.8.8"), 80);
            String ip = s.getLocalAddress().getHostAddress();
            s.close();
            return ip;
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    // ── State watcher ─────────────────────────────────────────────────────────

    private void startStateWatcher() {
        Timer t = new Timer(200, e -> {
            if (controller.getState() == GameController.GameState.GAME_OVER
                    && !isCardVisible(CARD_GAME_OVER)) {
                showGameOver();
            }
        });
        t.start();
    }

    private boolean isCardVisible(String cardName) {
        for (Component c : cardPanel.getComponents()) {
            if (c.isVisible()) {
                return switch (cardName) {
                    case CARD_MENU        -> c instanceof MainMenuPanel;
                    case CARD_GAME        -> c instanceof GamePanel;
                    case CARD_GAME_OVER   -> c instanceof GameOverPanel;
                    case CARD_LEADERBOARD -> c instanceof LeaderboardPanel;
                    case CARD_LOBBY       -> c instanceof LobbyPanel;
                    default -> false;
                };
            }
        }
        return false;
    }

    private Component findCard(String cardName) {
        for (Component c : cardPanel.getComponents()) {
            boolean m = switch (cardName) {
                case CARD_LEADERBOARD -> c instanceof LeaderboardPanel;
                case CARD_GAME_OVER   -> c instanceof GameOverPanel;
                case CARD_GAME        -> c instanceof GamePanel;
                case CARD_MENU        -> c instanceof MainMenuPanel;
                case CARD_LOBBY       -> c instanceof LobbyPanel;
                default -> false;
            };
            if (m) return c;
        }
        return null;
    }
}
