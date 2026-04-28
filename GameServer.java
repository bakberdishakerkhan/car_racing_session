package com.carracing.network;

import com.carracing.utils.Constants;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * GameServer — игровой сервер с поддержкой пароля.
 *
 * Протокол:
 *   Клиент → Сервер:
 *     AUTH:<password>           — аутентификация (первая команда)
 *     JOIN:<username>           — войти после AUTH
 *     POS:<x>:<y>:<score>      — позиция каждый кадр
 *     SCORE:<n>:<score>        — финальный счёт
 *     START_GAME               — хост начинает игру
 *     PING                     — проверка связи
 *
 *   Сервер → Клиент:
 *     NEED_AUTH                — требуется пароль
 *     AUTH_OK                  — пароль принят
 *     AUTH_FAIL                — неверный пароль
 *     WELCOME:<playerId>       — ID игрока (1 или 2)
 *     WAIT                     — ждать второго / ждать старта
 *     PLAYER_JOINED:<id>:<name> — другой игрок подключился
 *     START:<p1>:<p2>          — старт игры
 *     OPPONENT:<x>:<y>:<score> — позиция соперника
 *     OPPONENT_DEAD            — соперник умер
 *     SCORE_BOARD:<n1>:<s1>:<n2>:<s2> — финальные результаты
 *     FULL                     — нет мест
 *     PONG                     — ответ на PING
 */
public class GameServer {

    private final int    port;
    private final String password; // null или "" = без пароля

    private volatile boolean running = false;
    private ServerSocket serverSocket;

    private final List<ClientHandler>   room        = new ArrayList<>();
    private final Object                roomLock    = new Object();
    private final Map<Integer, String>  playerNames = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> finalScores = new ConcurrentHashMap<>();

    private static volatile boolean INSTANCE_RUNNING = false;

    /**
     * @param port     порт сервера
     * @param password пароль комнаты (null или "" = без пароля)
     */
    public GameServer(int port, String password) {
        this.port     = port;
        this.password = (password == null) ? "" : password.trim();
    }

    public GameServer(int port) {
        this(port, "");
    }

    public boolean hasPassword() { return !password.isEmpty(); }

    public void start() {
        if (INSTANCE_RUNNING) {
            System.out.println("[Server] Already running.");
            return;
        }
        INSTANCE_RUNNING = true;
        running = true;
        try {
            serverSocket = new ServerSocket();
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress(port));
            System.out.println("[Server] Started on port " + port
                    + (hasPassword() ? " [password protected]" : " [open]"));

            while (running) {
                try {
                    Socket client = serverSocket.accept();
                    client.setTcpNoDelay(true);
                    synchronized (roomLock) {
                        if (room.size() >= 2) {
                            PrintWriter pw = new PrintWriter(client.getOutputStream(), true);
                            pw.println("FULL");
                            client.close();
                            continue;
                        }
                        int id = room.size() + 1;
                        ClientHandler h = new ClientHandler(client, id);
                        room.add(h);
                        Thread t = new Thread(h, "server-p" + id);
                        t.setDaemon(true);
                        t.start();
                        System.out.println("[Server] Player " + id + " connected.");
                    }
                } catch (SocketException e) {
                    if (running) System.err.println("[Server] Accept: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[Server] Cannot start: " + e.getMessage());
        } finally {
            INSTANCE_RUNNING = false;
            stop();
        }
    }

    public void stop() {
        running = false;
        INSTANCE_RUNNING = false;
        synchronized (roomLock) {
            for (ClientHandler h : room) {
                h.close();
            }
            room.clear();
        }
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}
        System.out.println("[Server] Stopped.");
    }

    private void broadcast(int senderId, String msg) {
        synchronized (roomLock) {
            for (ClientHandler h : room) {
                if (h.playerId != senderId) {
                    h.send(msg);
                }
            }
        }
    }

    private void sendTo(int id, String msg) {
        synchronized (roomLock) {
            for (ClientHandler h : room) {
                if (h.playerId == id) {
                    h.send(msg);
                    return;
                }
            }
        }
    }

    private boolean bothConnected() {
        synchronized (roomLock) {
            return room.size() == 2;
        }
    }

    private void sendScoreBoard() {
        String n1 = playerNames.getOrDefault(1, "P1");
        String n2 = playerNames.getOrDefault(2, "P2");
        int    s1 = finalScores.getOrDefault(1, 0);
        int    s2 = finalScores.getOrDefault(2, 0);
        String msg = "SCORE_BOARD:" + n1 + ":" + s1 + ":" + n2 + ":" + s2;
        sendTo(1, msg);
        sendTo(2, msg);
        finalScores.clear();
    }

    // ==================== ClientHandler ====================

    private class ClientHandler implements Runnable {
        final int    playerId;
        final Socket socket;
        PrintWriter  out;
        String       username;
        boolean      authenticated;

        ClientHandler(Socket socket, int playerId) {
            this.socket        = socket;
            this.playerId      = playerId;
            this.username      = "Player" + playerId;
            this.authenticated = !hasPassword(); // без пароля — сразу OK
        }

        @Override
        public void run() {
            try {
                out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));

                // Аутентификация
                if (hasPassword()) {
                    send("NEED_AUTH");
                    String authCmd = in.readLine();
                    if (authCmd == null || !authCmd.startsWith("AUTH:")) {
                        send("AUTH_FAIL");
                        return;
                    }
                    String provided = authCmd.substring(5).trim();
                    if (!provided.equals(password)) {
                        send("AUTH_FAIL");
                        System.out.println("[Server] P" + playerId + " wrong password.");
                        return;
                    }
                    send("AUTH_OK");
                    authenticated = true;
                }

                send("WELCOME:" + playerId);

                // Ждем команды от клиента
                String line;
                while ((line = in.readLine()) != null) {
                    handle(line.trim());
                }

            } catch (IOException e) {
                System.out.println("[Server] P" + playerId + " error: " + e.getMessage());
            } finally {
                onDisconnect();
            }
        }

        private void handle(String cmd) {
            System.out.println("[Server] P" + playerId + " CMD: " + cmd);

            if (cmd.startsWith("JOIN:")) {
                // Игнорируем повторные JOIN
                if (playerNames.containsKey(playerId)) {
                    System.out.println("[Server] P" + playerId + " already joined, ignoring");
                    return;
                }

                username = cmd.substring(5).trim();
                if (username.isEmpty()) username = "Player" + playerId;
                playerNames.put(playerId, username);

                System.out.println("[Server] P" + playerId + " name: " + username);

                // Уведомляем другого игрока о подключении
                broadcast(playerId, "PLAYER_JOINED:" + playerId + ":" + username);

                // Если оба подключены - отправляем WAIT (ждем START_GAME)
                if (bothConnected()) {
                    sendTo(1, "WAIT");
                    sendTo(2, "WAIT");
                    System.out.println("[Server] Both connected. Waiting for START_GAME from host.");
                }

            } else if (cmd.startsWith("POS:")) {
                // Пересылаем позицию сопернику
                broadcast(playerId, "OPPONENT:" + cmd.substring(4));

            } else if (cmd.startsWith("SCORE:")) {
                // Финальный счет
                String[] p = cmd.split(":");
                if (p.length >= 3) {
                    try {
                        finalScores.put(playerId, Integer.parseInt(p[2]));
                        broadcast(playerId, "OPPONENT_DEAD");
                        if (finalScores.size() >= 2) {
                            sendScoreBoard();
                        }
                    } catch (NumberFormatException ignored) {}
                }

            } else if (cmd.equals("START_GAME")) {
                // Только хост (playerId == 1) может начать игру
                System.out.println("[Server] START_GAME received from P" + playerId);

                if (playerId == 1) {
                    String p1 = playerNames.getOrDefault(1, "Player1");
                    String p2 = playerNames.getOrDefault(2, "Player2");

                    System.out.println("[Server] Starting game: " + p1 + " vs " + p2);

                    // Отправляем START обоим игрокам
                    sendTo(1, "START:" + p1 + ":" + p2);
                    if (bothConnected()) {
                        sendTo(2, "START:" + p1 + ":" + p2);
                    }
                    System.out.println("[Server] START sent to both players");
                }

            } else if (cmd.equals("PING")) {
                send("PONG");
            }
        }

        private void onDisconnect() {
            synchronized (roomLock) {
                room.remove(this);
            }
            playerNames.remove(playerId);
            broadcast(playerId, "OPPONENT_DEAD");
            close();
            System.out.println("[Server] P" + playerId + " disconnected. Room size: " + room.size());
        }

        void send(String msg) {
            if (out != null) {
                out.println(msg);
                System.out.println("[Server] → P" + playerId + ": " + msg);
            }
        }

        void close() {
            try {
                if (!socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException i) {}
        }
    }

    // Точка входа для запуска сервера отдельно
    public static void main(String[] args) {
        String pw   = args.length > 1 ? args[1] : "";
        int    port = args.length > 0 ? Integer.parseInt(args[0]) : Constants.SERVER_PORT;
        new GameServer(port, pw).start();
    }
}