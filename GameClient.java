package com.carracing.network;

import com.carracing.utils.Constants;

import java.io.*;
import java.net.*;

/**
 * GameClient — клиент игрового сервера с поддержкой пароля.
 */
public class GameClient {

    private final String host;
    private final int    port;

    private Socket        socket;
    private PrintWriter   out;
    private volatile boolean connected = false;

    // Состояние соперника
    private volatile double  opponentX     = -999;
    private volatile double  opponentY     = -999;
    private volatile int     opponentScore = 0;
    private volatile boolean opponentDead  = false;

    // Матч
    private volatile int     myPlayerId   = 0;
    private volatile String  player1Name  = "";
    private volatile String  player2Name  = "";
    private volatile boolean gameStarted  = false;
    private volatile boolean waitingForOpponent = false;
    private volatile boolean authFailed   = false;
    private volatile boolean needAuth     = false;

    // Итоги
    private volatile String  scoreBoardData = "";
    private volatile boolean scoreReceived  = false;

    public interface MultiplayerListener {
        void onNeedAuth();
        void onAuthOk();
        void onAuthFail();
        void onWaiting();
        void onGameStart(String p1, String p2);
        void onOpponentMove(double x, double y, int score);
        void onOpponentDead();
        void onScoreBoard(String p1, int s1, String p2, int s2);
        void onDisconnected();
        void onRoomFull();
    }

    // Адаптер с пустыми реализациями
    public static class MultiplayerAdapter implements MultiplayerListener {
        public void onNeedAuth()   {}
        public void onAuthOk()     {}
        public void onAuthFail()   {}
        public void onWaiting()    {}
        public void onGameStart(String p1, String p2) {}
        public void onOpponentMove(double x, double y, int score) {}
        public void onOpponentDead()  {}
        public void onScoreBoard(String p1, int s1, String p2, int s2) {}
        public void onDisconnected()  {}
        public void onRoomFull()      {}
    }

    private MultiplayerListener listener;

    public GameClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void setListener(MultiplayerListener listener) { this.listener = listener; }

    // ── Подключение ───────────────────────────────────────────────────────────

    public boolean connect() {
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 3000);
            socket.setTcpNoDelay(true);
            out       = new PrintWriter(socket.getOutputStream(), true);
            connected = true;
            System.out.println("[Client] Connected to " + host + ":" + port);
            startListenerThread();
            return true;
        } catch (IOException e) {
            System.err.println("[Client] Cannot connect: " + e.getMessage());
            return false;
        }
    }

    private void startListenerThread() {
        Thread t = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()))) {
                String line;
                while (connected && (line = in.readLine()) != null) {
                    handleMessage(line.trim());
                }
            } catch (IOException e) {
                if (connected) System.err.println("[Client] Lost connection.");
            } finally {
                connected = false;
                if (listener != null) listener.onDisconnected();
            }
        }, "client-listener");
        t.setDaemon(true);
        t.start();
    }

    private void handleMessage(String msg) {
        System.out.println("[Client] ← " + msg);

        switch (msg) {
            case "NEED_AUTH"     -> { needAuth = true;  if (listener != null) listener.onNeedAuth(); }
            case "AUTH_OK"       -> { if (listener != null) listener.onAuthOk(); }
            case "AUTH_FAIL"     -> { authFailed = true; if (listener != null) listener.onAuthFail(); }
            case "WAIT"          -> { waitingForOpponent = true; if (listener != null) listener.onWaiting(); }
            case "OPPONENT_DEAD" -> { opponentDead = true; if (listener != null) listener.onOpponentDead(); }
            case "FULL"          -> { if (listener != null) listener.onRoomFull(); disconnect(); }
            case "PONG"          -> {}
            default -> {
                if (msg.startsWith("WELCOME:")) {
                    myPlayerId = Integer.parseInt(msg.substring(8).trim());
                    System.out.println("[Client] My player ID: " + myPlayerId);

                } else if (msg.startsWith("PLAYER_JOINED:")) {
                    String[] parts = msg.split(":");
                    if (parts.length >= 3) {
                        int playerId = Integer.parseInt(parts[1]);
                        String name = parts[2];
                        System.out.println("[Client] Player " + playerId + " (" + name + ") joined");

                        if (playerId == 1) player1Name = name;
                        else if (playerId == 2) player2Name = name;

                        // Уведомляем что кто-то подключился
                        if (listener != null) listener.onWaiting();
                    }

                } else if (msg.startsWith("START:")) {
                    // ✅ Игра начинается ТОЛЬКО здесь
                    if (!gameStarted) {  // Защита от двойного запуска
                        String[] p = msg.split(":");
                        player1Name = p.length > 1 ? p[1] : "Player1";
                        player2Name = p.length > 2 ? p[2] : "Player2";
                        gameStarted = true;
                        waitingForOpponent = false;

                        System.out.println("[Client] Game started! " + player1Name + " vs " + player2Name);

                        if (listener != null) {
                            listener.onGameStart(player1Name, player2Name);
                        }
                    }

                } else if (msg.startsWith("OPPONENT:")) {
                    String[] p = msg.split(":");
                    if (p.length >= 4) {
                        try {
                            opponentX     = Double.parseDouble(p[1]);
                            opponentY     = Double.parseDouble(p[2]);
                            opponentScore = Integer.parseInt(p[3]);
                            if (listener != null)
                                listener.onOpponentMove(opponentX, opponentY, opponentScore);
                        } catch (NumberFormatException ignored) {}
                    }
                } else if (msg.startsWith("SCORE_BOARD:")) {
                    String[] p = msg.split(":");
                    if (p.length >= 5) {
                        try {
                            scoreReceived = true;
                            if (listener != null)
                                listener.onScoreBoard(p[1], Integer.parseInt(p[2]),
                                        p[3], Integer.parseInt(p[4]));
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
        }
    }

    // ── Отправка ─────────────────────────────────────────────────────────────

    /** Отправить пароль (после NEED_AUTH). */
    public void sendAuth(String password) { send("AUTH:" + password); }

    // В GameClient.java, метод join():
    public void join(String username) {
        if (gameStarted) {
            System.out.println("[Client] Game already started, ignoring join()");
            return;
        }
        send("JOIN:" + username);
    }
    public void sendPosition(double x, double y, int score) {
        if (connected && gameStarted)
            send(String.format("POS:%.1f:%.1f:%d", x, y, score));
    }
    public void sendFinalScore(String username, int score) { send("SCORE:" + username + ":" + score); }
    public void sendStartGame() {
        send("START_GAME");
    }
    public void ping()                                     { send("PING"); }

    private void send(String msg) {
        if (out != null && connected) out.println(msg);
    }

    public void disconnect() {
        connected = false;
        try { if (socket != null && !socket.isClosed()) socket.close(); }
        catch (IOException ignored) {}
    }

    // ── Геттеры ───────────────────────────────────────────────────────────────

    public boolean isConnected()          { return connected; }
    public boolean isGameStarted()        { return gameStarted; }
    public boolean isWaitingForOpponent() { return waitingForOpponent; }
    public boolean isOpponentDead()       { return opponentDead; }
    public boolean isAuthFailed()         { return authFailed; }

    public double  getOpponentX()         { return opponentX; }
    public double  getOpponentY()         { return opponentY; }
    public int     getOpponentScore()     { return opponentScore; }
    public int     getMyPlayerId()        { return myPlayerId; }
    public String  getPlayer1Name()       { return player1Name; }
    public String  getPlayer2Name()       { return player2Name; }
    public String  getOpponentName()      { return myPlayerId == 1 ? player2Name : player1Name; }
}
