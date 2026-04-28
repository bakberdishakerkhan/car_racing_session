package com.carracing.network;

import java.io.*;
import java.net.*;
import java.util.*;

/**
 * LobbyClient — подключается к LobbyServer.
 * Используется для:
 *   - регистрации комнаты хостом
 *   - получения списка комнат клиентом
 *   - входа в комнату
 */
public class LobbyClient {

    private final String lobbyHost;
    private final int    lobbyPort;

    public LobbyClient(String lobbyHost, int lobbyPort) {
        this.lobbyHost = lobbyHost;
        this.lobbyPort = lobbyPort;
    }

    // ── Базовый метод: отправить команду и получить ответ ─────────────────────

    private String sendCommand(String command) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(lobbyHost, lobbyPort), 3000); // таймаут 3 сек
            PrintWriter  out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));
            out.println(command);
            String response = in.readLine();
            return response != null ? response : "";
        } catch (IOException e) {
            System.err.println("[LobbyClient] Error sending command: " + command + " - " + e.getMessage());
            return "ERROR:" + e.getMessage();
        }
    }

    // ── Публичный API ─────────────────────────────────────────────────────────

    /**
     * Зарегистрировать комнату в лобби.
     * @return roomId если успешно, null если ошибка
     */
    public String registerRoom(String roomName, String hostName,
                               String hostIp, int gamePort, boolean hasPassword) {
        String cmd = "REGISTER:" + roomName + ":" + hostName + ":"
                + hostIp + ":" + gamePort + ":" + hasPassword;
        String resp = sendCommand(cmd);
        if (resp.startsWith("REGISTERED:")) {
            return resp.substring(11).trim();
        }
        System.err.println("[LobbyClient] Register failed: " + resp);
        return null;
    }

    /**
     * Получить список активных комнат.
     * @return список LobbyRoom (пустой если нет комнат или ошибка)
     */
    public List<LobbyRoom> getRooms() {
        String resp = sendCommand("LIST");
        List<LobbyRoom> list = new ArrayList<>();
        if (resp.equals("ROOMS:EMPTY") || resp.startsWith("ERROR")) return list;
        if (resp.startsWith("ROOMS:")) {
            String data = resp.substring(6);
            for (String part : data.split(";")) {
                if (part.isBlank()) continue;
                try { list.add(LobbyRoom.deserialize(part)); }
                catch (Exception e) {
                    System.err.println("[LobbyClient] Bad room data: " + part);
                }
            }
        }
        return list;
    }

    /**
     * Войти в комнату — получить данные GameServer.
     * @return "hostIp:gamePort" или null если ошибка
     */
    public String joinRoom(String roomId) {
        String resp = sendCommand("JOIN:" + roomId);
        if (resp.startsWith("JOIN_OK:")) {
            return resp.substring(8).trim(); // "ip:port"
        }
        String reason = resp.startsWith("JOIN_FAIL:") ? resp.substring(10) : resp;
        System.err.println("[LobbyClient] Join failed: " + reason);
        return null;
    }

    /** Удалить свою комнату из лобби (при закрытии). */
    public void leaveRoom(String roomId) {
        sendCommand("LEAVE:" + roomId);
    }

    /** Отправить heartbeat (вызывается периодически хостом). */
    public boolean sendHeartbeat(String roomId) {
        try {
            String resp = sendCommand("HEARTBEAT:" + roomId);
            return "OK".equals(resp);
        } catch (Exception e) {
            System.err.println("[LobbyClient] Heartbeat error: " + e.getMessage());
            return false;
        }
    }


    /** Проверить доступность лобби-сервера. */
    public boolean ping() {
        return "PONG".equals(sendCommand("PING"));
    }

    public String getLobbyHost() { return lobbyHost; }
    public int    getLobbyPort() { return lobbyPort; }
}
