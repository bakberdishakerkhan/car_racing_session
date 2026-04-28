package com.carracing.network;

import com.carracing.utils.Constants;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * LobbyServer — центральный сервер регистрации комнат.
 *
 * Запускается один раз (хостом или на выделенном ПК).
 * Все GameServer-ы регистрируются здесь.
 * Клиенты запрашивают список комнат здесь.
 *
 * Протокол (текстовый):
 *   Клиент → LobbyServer:
 *     REGISTER:<roomName>:<hostName>:<hostIp>:<gamePort>:<hasPassword>
 *                              — зарегистрировать комнату
 *     LIST                     — получить список комнат
 *     JOIN:<roomId>            — войти в комнату (увеличивает счётчик)
 *     LEAVE:<roomId>           — покинуть / удалить комнату
 *     HEARTBEAT:<roomId>       — комната ещё жива
 *     PING                     — проверка связи
 *
 *   LobbyServer → Клиент:
 *     REGISTERED:<roomId>      — комната зарегистрирована
 *     ROOMS:<room1>;<room2>;…  — список комнат (пусто если нет)
 *     ROOMS:EMPTY              — нет комнат
 *     JOIN_OK:<hostIp>:<gamePort> — данные для подключения к GameServer
 *     JOIN_FAIL:<reason>       — не удалось войти
 *     OK                       — успех
 *     PONG                     — ответ на PING
 */
public class LobbyServer {

    public static final int LOBBY_PORT = 12344; // порт лобби-сервера

    private final int port;
    private volatile boolean running = false;
    private ServerSocket serverSocket;

    /** Все активные комнаты: roomId → LobbyRoom. */
    private final Map<String, LobbyRoom>   rooms    = new ConcurrentHashMap<>();
    /** Время последнего heartbeat: roomId → timestamp. */
    private final Map<String, Long>        heartbeat = new ConcurrentHashMap<>();

    private static volatile boolean INSTANCE_RUNNING = false;

    public LobbyServer(int port) {
        this.port = port;
    }

    public void start() {
        if (INSTANCE_RUNNING) {
            System.out.println("[Lobby] Already running.");
            return;
        }
        INSTANCE_RUNNING = true;
        running = true;

        // Поток очистки устаревших комнат (каждые 15 сек)
        Thread cleaner = new Thread(this::cleanupLoop, "lobby-cleaner");
        cleaner.setDaemon(true);
        cleaner.start();

        try {
            serverSocket = new ServerSocket();
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress(port));
            System.out.println("[Lobby] Server started on port " + port);

            while (running) {
                try {
                    Socket client = serverSocket.accept();
                    client.setTcpNoDelay(true);
                    Thread t = new Thread(new LobbyClientHandler(client), "lobby-client");
                    t.setDaemon(true);
                    t.start();
                } catch (SocketException e) {
                    if (running) System.err.println("[Lobby] Accept error: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[Lobby] Cannot start: " + e.getMessage());
        } finally {
            INSTANCE_RUNNING = false;
            stop();
        }
    }

    public void stop() {
        running = false;
        INSTANCE_RUNNING = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close();
        } catch (IOException ignored) {}
        System.out.println("[Lobby] Stopped.");
    }

    /** Удаляет комнаты без heartbeat дольше 30 секунд. */
    private void cleanupLoop() {
        while (running) {
            try {
                Thread.sleep(15_000);
                long now = System.currentTimeMillis();
                heartbeat.entrySet().removeIf(e -> {
                    if (now - e.getValue() > 30_000) {
                        rooms.remove(e.getKey());
                        System.out.println("[Lobby] Removed stale room: " + e.getKey());
                        return true;
                    }
                    return false;
                });
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    // ── ClientHandler ─────────────────────────────────────────────────────────

    private class LobbyClientHandler implements Runnable {
        private final Socket socket;

        LobbyClientHandler(Socket socket) { this.socket = socket; }

        @Override
        public void run() {
            try (
                    BufferedReader in  = new BufferedReader(
                            new InputStreamReader(socket.getInputStream()));
                    PrintWriter    out = new PrintWriter(socket.getOutputStream(), true)
            ) {
                String line;
                while ((line = in.readLine()) != null) {
                    String response = handle(line.trim());
                    out.println(response);
                }
            } catch (IOException e) {
                // клиент отключился
            } finally {
                try { socket.close(); } catch (IOException ignored) {}
            }
        }

        private String handle(String cmd) {
            System.out.println("[Lobby] CMD: " + cmd);

            // REGISTER:<roomName>:<hostName>:<hostIp>:<gamePort>:<hasPassword>
            if (cmd.startsWith("REGISTER:")) {
                String[] p = cmd.substring(9).split(":");
                if (p.length < 5) return "ERROR:Bad format";
                String roomName   = p[0];
                String hostName   = p[1];
                String hostIp     = p[2];
                int    gamePort;
                try { gamePort = Integer.parseInt(p[3]); }
                catch (NumberFormatException e) { return "ERROR:Bad port"; }
                boolean hasPw = Boolean.parseBoolean(p[4]);

                String roomId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                LobbyRoom room = new LobbyRoom(roomId, roomName, hostName,
                        hostIp, gamePort, hasPw);
                rooms.put(roomId, room);
                heartbeat.put(roomId, System.currentTimeMillis());
                System.out.println("[Lobby] Registered: " + room);
                return "REGISTERED:" + roomId;
            }

            // LIST — вернуть список комнат
            if (cmd.equals("LIST")) {
                if (rooms.isEmpty()) return "ROOMS:EMPTY";
                String list = rooms.values().stream()
                        .map(LobbyRoom::serialize)
                        .collect(Collectors.joining(";"));
                return "ROOMS:" + list;
            }

            // JOIN:<roomId> — клиент хочет войти
            if (cmd.startsWith("JOIN:")) {
                String roomId = cmd.substring(5).trim();
                LobbyRoom room = rooms.get(roomId);
                if (room == null)   return "JOIN_FAIL:Room not found";
                if (room.isFull())  return "JOIN_FAIL:Room is full";
                room.incrementPlayers();
                return "JOIN_OK:" + room.getHostIp() + ":" + room.getGamePort();
            }

            // LEAVE:<roomId> — хост закрыл комнату
            if (cmd.startsWith("LEAVE:")) {
                String roomId = cmd.substring(6).trim();
                rooms.remove(roomId);
                heartbeat.remove(roomId);
                return "OK";
            }

            // HEARTBEAT:<roomId> — комната жива
            if (cmd.startsWith("HEARTBEAT:")) {
                String roomId = cmd.substring(10).trim();
                if (rooms.containsKey(roomId)) {
                    heartbeat.put(roomId, System.currentTimeMillis());
                    return "OK";
                }
                return "ERROR:Unknown room";
            }

            if (cmd.equals("PING")) return "PONG";
            return "UNKNOWN";
        }
    }

    public static void main(String[] args) {
        new LobbyServer(LOBBY_PORT).start();
    }
}
