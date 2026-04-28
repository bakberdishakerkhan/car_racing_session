package com.carracing.network;

import java.io.Serializable;

/**
 * LobbyRoom — описание одной игровой комнаты в лобби.
 * Передаётся в текстовом формате через сокет.
 *
 * Формат строки: id|roomName|hostIp|gamePort|hasPassword|playerCount|maxPlayers
 */
public class LobbyRoom {

    private final String  id;           // UUID комнаты
    private final String  roomName;     // название комнаты (задаёт хост)
    private final String  hostIp;       // IP хоста
    private final int     gamePort;     // порт GameServer этого хоста
    private final boolean hasPassword;  // есть ли пароль
    private       int     playerCount;  // текущее число игроков (0, 1, 2)
    private final int     maxPlayers;   // всегда 2
    private final String  hostName;     // имя хоста (для отображения)

    public LobbyRoom(String id, String roomName, String hostName,
                     String hostIp, int gamePort, boolean hasPassword) {
        this.id          = id;
        this.roomName    = roomName;
        this.hostName    = hostName;
        this.hostIp      = hostIp;
        this.gamePort    = gamePort;
        this.hasPassword = hasPassword;
        this.playerCount = 1; // хост уже в комнате
        this.maxPlayers  = 2;
    }

    // ── Сериализация ─────────────────────────────────────────────────────────

    /** Сериализовать в строку для передачи по сети. */
    public String serialize() {
        return String.join("|",
                id, roomName, hostName, hostIp,
                String.valueOf(gamePort),
                String.valueOf(hasPassword),
                String.valueOf(playerCount),
                String.valueOf(maxPlayers)
        );
    }

    /** Десериализовать из строки. */
    public static LobbyRoom deserialize(String s) {
        String[] p = s.split("\\|");
        if (p.length < 8) throw new IllegalArgumentException("Bad LobbyRoom: " + s);
        LobbyRoom r = new LobbyRoom(
                p[0], p[1], p[2], p[3],
                Integer.parseInt(p[4]),
                Boolean.parseBoolean(p[5])
        );
        r.playerCount = Integer.parseInt(p[6]);
        return r;
    }

    // ── Геттеры ───────────────────────────────────────────────────────────────

    public String  getId()          { return id; }
    public String  getRoomName()    { return roomName; }
    public String  getHostName()    { return hostName; }
    public String  getHostIp()      { return hostIp; }
    public int     getGamePort()    { return gamePort; }
    public boolean hasPassword()    { return hasPassword; }
    public int     getPlayerCount() { return playerCount; }
    public int     getMaxPlayers()  { return maxPlayers; }
    public boolean isFull()         { return playerCount >= maxPlayers; }

    public void setPlayerCount(int c) { this.playerCount = c; }
    public void incrementPlayers()    { playerCount = Math.min(playerCount + 1, maxPlayers); }
    public void decrementPlayers()    { playerCount = Math.max(playerCount - 1, 0); }

    @Override
    public String toString() {
        return String.format("LobbyRoom{id=%s, name='%s', host=%s:%d, pw=%b, players=%d/%d}",
                id, roomName, hostIp, gamePort, hasPassword, playerCount, maxPlayers);
    }
}
