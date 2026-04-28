package com.carracing.view;

import com.carracing.network.GameClient;
import com.carracing.network.GameServer;
import com.carracing.network.LobbyClient;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class WaitingRoomPanel extends JPanel {

    private final MainFrame      mainFrame;
    private final String         playerName;
    private final String         roomName;
    private final String         password;
    private final int            gamePort;
    private final LobbyClient    lobbyClient;
    private final GameServer     gameServer;
    private final GameClient     gameClient;
    private final String         roomId;
    private final boolean        isHost;

    private JLabel               statusLabel;
    private JLabel               playersLabel;
    private JButton              startButton;
    private JButton              cancelButton;
    private javax.swing.Timer    statusTimer;

    private volatile int         connectedPlayers = 1;
    private volatile boolean     gameStarted = false;
    private volatile String      opponentName = "";

    private static final Color BG       = new Color(0x1A1A2E);
    private static final Color BG_DARK  = new Color(0x0F3460);
    private static final Color GOLD     = new Color(0xFFD700);
    private static final Color GREEN    = new Color(0x4CAF50);
    private static final Color RED      = new Color(0xF44336);

    // Конструктор для ХОСТА
    public WaitingRoomPanel(MainFrame mainFrame, String playerName,
                            String roomName, String password, int gamePort,
                            LobbyClient lobbyClient, GameServer gameServer,
                            GameClient hostClient, String roomId) {
        this.mainFrame    = mainFrame;
        this.playerName   = playerName;
        this.roomName     = roomName;
        this.password     = password;
        this.gamePort     = gamePort;
        this.lobbyClient  = lobbyClient;
        this.gameServer   = gameServer;
        this.gameClient   = hostClient;
        this.roomId       = roomId;
        this.isHost       = true;

        System.out.println("[WaitingRoom] HOST constructor - player: " + playerName);

        setLayout(new BorderLayout());
        setBackground(BG);
        buildUI();
        setupHostListener();

        // Запускаем heartbeat и проверку статуса
        startStatusUpdater();

        // Сразу отправляем JOIN на сервер
        gameClient.join(playerName);
    }

    // Конструктор для КЛИЕНТА
    public WaitingRoomPanel(MainFrame mainFrame, String playerName,
                            String roomName, boolean hasPassword,
                            GameClient client) {
        this.mainFrame    = mainFrame;
        this.playerName   = playerName;
        this.roomName     = roomName;
        this.password     = "";
        this.gamePort     = 0;
        this.lobbyClient  = null;
        this.gameServer   = null;
        this.gameClient   = client;
        this.roomId       = null;
        this.isHost       = false;

        System.out.println("[WaitingRoom] CLIENT constructor - player: " + playerName);

        setLayout(new BorderLayout());
        setBackground(BG);
        buildUI();
        setupClientListener();

        // Сразу отправляем JOIN на сервер
        gameClient.join(playerName);
        updateStatus("Connected! Waiting for host to start...", GREEN);
    }

    private void buildUI() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(BG);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        // Иконка
        JLabel emoji = new JLabel(isHost ? "🏠" : "🚪", SwingConstants.CENTER);
        emoji.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 50));
        emoji.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(emoji);
        mainPanel.add(Box.createVerticalStrut(10));

        // Заголовок
        JLabel title = new JLabel(isHost ? "WAITING ROOM" : "JOINED ROOM", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 38));
        title.setForeground(GOLD);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(title);
        mainPanel.add(Box.createVerticalStrut(10));

        // Название комнаты
        JLabel roomLabel = new JLabel("Room: " + roomName, SwingConstants.CENTER);
        roomLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        roomLabel.setForeground(new Color(0xCCCCCC));
        roomLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(roomLabel);
        mainPanel.add(Box.createVerticalStrut(20));

        // Информационная панель
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(BG_DARK);
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x2196F3), 2),
                BorderFactory.createEmptyBorder(15, 20, 15, 20)
        ));
        infoPanel.setMaximumSize(new Dimension(400, isHost ? 160 : 100));

        // Имя игрока
        JLabel playerLabel = new JLabel("Player: " + playerName);
        playerLabel.setForeground(new Color(0x90EE90));
        playerLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        playerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        infoPanel.add(playerLabel);
        infoPanel.add(Box.createVerticalStrut(5));

        if (isHost) {
            JLabel ipLabel = new JLabel("IP: " + getLocalIp() + ":" + gamePort);
            ipLabel.setForeground(new Color(0xAAAAAA));
            ipLabel.setFont(new Font("Arial", Font.PLAIN, 14));
            ipLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            infoPanel.add(ipLabel);
            infoPanel.add(Box.createVerticalStrut(5));

            JLabel pwLabel = new JLabel("Password: " + (password.isEmpty() ? "None" : "Yes"));
            pwLabel.setForeground(new Color(0xAAAAAA));
            pwLabel.setFont(new Font("Arial", Font.PLAIN, 14));
            pwLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            infoPanel.add(pwLabel);
            infoPanel.add(Box.createVerticalStrut(5));
        }

        playersLabel = new JLabel("Players: " + connectedPlayers + " / 2");
        playersLabel.setForeground(new Color(0xFFD700));
        playersLabel.setFont(new Font("Arial", Font.BOLD, 16));
        playersLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        infoPanel.add(playersLabel);

        infoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(infoPanel);
        mainPanel.add(Box.createVerticalStrut(15));

        // Статус
        statusLabel = new JLabel(isHost ? "Waiting for opponent to join..."
                : "Connected! Waiting for host to start...");
        statusLabel.setFont(new Font("Arial", Font.ITALIC, 15));
        statusLabel.setForeground(new Color(0x888888));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(statusLabel);
        mainPanel.add(Box.createVerticalStrut(30));

        // Кнопки
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        btnPanel.setBackground(BG);
        btnPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        if (isHost) {
            startButton = makeBtn("▶  START GAME", GREEN);
            startButton.addActionListener(e -> startGame());
            btnPanel.add(startButton);
        }

        cancelButton = makeBtn(isHost ? "✕  Cancel Room" : "✕  Leave Room", RED);
        cancelButton.addActionListener(e -> leaveRoom());
        btnPanel.add(cancelButton);

        mainPanel.add(btnPanel);
        add(mainPanel, BorderLayout.CENTER);
    }

    // ==================== ХОСТ ====================

    private void setupHostListener() {
        gameClient.setListener(new GameClient.MultiplayerAdapter() {
            @Override
            public void onNeedAuth() {
                if (!password.isEmpty()) {
                    gameClient.sendAuth(password);
                }
            }

            @Override
            public void onAuthOk() {
                SwingUtilities.invokeLater(() ->
                        updateStatus("Room created. Waiting for opponent...", GREEN));
            }

            @Override
            public void onWaiting() {
                // Игнорируем - мы уже в комнате ожидания
                System.out.println("[WaitingRoom-HOST] onWaiting (ignored)");
            }

            @Override
            public void onGameStart(String p1, String p2) {
                System.out.println("[WaitingRoom-HOST] onGameStart: " + p1 + " vs " + p2);
                gameStarted = true;

                SwingUtilities.invokeLater(() -> {
                    updateStatus("🎮 Game starting...", GOLD);
                    if (statusTimer != null) {
                        statusTimer.stop();
                    }

                    // ✅ Сразу переключаемся на игру, без задержки
                    System.out.println("[WaitingRoom-HOST] Starting game NOW!");
                    mainFrame.startGameFromWaiting(gameClient, playerName, password);
                });
            }

            @Override
            public void onOpponentMove(double x, double y, int score) {
                // Игнорируем в комнате ожидания
            }

            @Override
            public void onOpponentDead() {
                // Игнорируем в комнате ожидания
            }

            @Override
            public void onDisconnected() {
                SwingUtilities.invokeLater(() -> {
                    connectedPlayers = Math.max(1, connectedPlayers - 1);
                    updatePlayerCount();
                    updateStatus("Opponent disconnected. Waiting...", new Color(0xFFD700));
                });
            }

            @Override
            public void onRoomFull() {
                // Игнорируем
            }

            @Override
            public void onScoreBoard(String p1, int s1, String p2, int s2) {
                // Игнорируем в комнате ожидания
            }
        });
    }

    private void startGame() {
        System.out.println("[WaitingRoom-HOST] START button clicked!");

        if (startButton != null) {
            startButton.setEnabled(false);
            startButton.setText("⏳ Starting...");
        }

        updateStatus("Starting game...", GOLD);

        // Отправляем START_GAME на сервер
        gameClient.sendStartGame();

        System.out.println("[WaitingRoom-HOST] START_GAME sent to server");
    }

    private void startStatusUpdater() {
        statusTimer = new javax.swing.Timer(2000, e -> {
            // Проверяем наличие второго игрока
            String opName = gameClient.getOpponentName();
            if (opName != null && !opName.isEmpty() && connectedPlayers < 2) {
                connectedPlayers = 2;
                opponentName = opName;
                SwingUtilities.invokeLater(() -> {
                    updatePlayerCount();
                    updateStatus("Player \"" + opponentName + "\" joined! Press START when ready.", GREEN);
                });
            }

            // Отправляем heartbeat в лобби
            if (roomId != null && lobbyClient != null) {
                new Thread(() -> {
                    lobbyClient.sendHeartbeat(roomId);
                }, "heartbeat").start();
            }
        });
        statusTimer.start();
    }

    // ==================== КЛИЕНТ ====================

    private void setupClientListener() {
        gameClient.setListener(new GameClient.MultiplayerAdapter() {
            @Override
            public void onNeedAuth() {
                SwingUtilities.invokeLater(() -> {
                    JPasswordField pwField = new JPasswordField(16);
                    pwField.setBackground(new Color(0x16213E));
                    pwField.setForeground(Color.WHITE);
                    pwField.setCaretColor(Color.WHITE);

                    int res = JOptionPane.showConfirmDialog(WaitingRoomPanel.this,
                            pwField, "Enter Room Password",
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

                    if (res == JOptionPane.OK_OPTION) {
                        String pw = new String(pwField.getPassword()).trim();
                        gameClient.sendAuth(pw);
                    }
                });
            }

            @Override
            public void onAuthOk() {
                SwingUtilities.invokeLater(() ->
                        updateStatus("Authenticated! Waiting for host to start...", GREEN));
            }

            @Override
            public void onAuthFail() {
                SwingUtilities.invokeLater(() -> {
                    updateStatus("Wrong password!", RED);
                    JOptionPane.showMessageDialog(WaitingRoomPanel.this,
                            "Incorrect password!\nReturning to menu.",
                            "Auth Failed", JOptionPane.ERROR_MESSAGE);
                    gameClient.disconnect();
                    mainFrame.showMenu();
                });
            }

            @Override
            public void onWaiting() {
                // Игнорируем
                System.out.println("[WaitingRoom-CLIENT] onWaiting (ignored)");
            }

            @Override
            public void onGameStart(String p1, String p2) {
                // ✅ ВАЖНО: игра начинается ТОЛЬКО здесь!
                System.out.println("[WaitingRoom-CLIENT] onGameStart: " + p1 + " vs " + p2);
                gameStarted = true;

                SwingUtilities.invokeLater(() -> {
                    updateStatus("🎮 Game starting...", GOLD);

                    // Задержка 1 секунда
                    javax.swing.Timer delay = new javax.swing.Timer(1000, evt -> {
                        System.out.println("[WaitingRoom-CLIENT] Starting game NOW!");
                        mainFrame.startGameFromWaiting(gameClient, playerName, "");
                    });
                    delay.setRepeats(false);
                    delay.start();
                });
            }

            @Override
            public void onOpponentMove(double x, double y, int score) {
                // Игнорируем
            }

            @Override
            public void onOpponentDead() {
                // Игнорируем
            }

            @Override
            public void onDisconnected() {
                SwingUtilities.invokeLater(() -> {
                    updateStatus("Disconnected from server!", RED);
                    JOptionPane.showMessageDialog(WaitingRoomPanel.this,
                            "Lost connection to server.\nReturning to menu.",
                            "Disconnected", JOptionPane.ERROR_MESSAGE);
                    gameClient.disconnect();
                    mainFrame.showMenu();
                });
            }

            @Override
            public void onRoomFull() {}

            @Override
            public void onScoreBoard(String p1, int s1, String p2, int s2) {}
        });
    }

    // ==================== ОБЩИЕ МЕТОДЫ ====================

    private void leaveRoom() {
        int result = JOptionPane.showConfirmDialog(this,
                isHost ? "Close this room and return to menu?"
                        : "Leave this room and return to menu?",
                "Leave Room", JOptionPane.YES_NO_OPTION);

        if (result == JOptionPane.YES_OPTION) {
            if (statusTimer != null) statusTimer.stop();

            if (isHost && roomId != null && lobbyClient != null) {
                new Thread(() -> lobbyClient.leaveRoom(roomId)).start();
            }

            gameClient.disconnect();

            if (isHost && gameServer != null) {
                gameServer.stop();
            }

            mainFrame.showMenu();
        }
    }

    private void updateStatus(String text, Color color) {
        if (statusLabel != null) {
            statusLabel.setText(text);
            statusLabel.setForeground(color);
            System.out.println("[WaitingRoom] Status: " + text);
        }
    }

    private void updatePlayerCount() {
        if (playersLabel != null) {
            playersLabel.setText("Players: " + connectedPlayers + " / 2");
            playersLabel.setForeground(connectedPlayers >= 2 ? GREEN : new Color(0xFFD700));
        }
    }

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

    private JButton makeBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 16));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(220, 50));
        btn.setOpaque(true);
        Color hover = bg.darker();
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(hover); }
            @Override public void mouseExited(MouseEvent e) { btn.setBackground(bg); }
        });
        return btn;
    }
}