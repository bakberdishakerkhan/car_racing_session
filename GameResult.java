package com.carracing.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * GameResult — POJO для результата одной сыгранной партии.
 * Сохраняется в файл (FileManager) и в БД (PlayerDAO).
 */
public class GameResult {

    private int           id;          // из БД
    private String        username;
    private int           score;
    private int           durationSec; // длительность в секундах
    private int           level;       // финальный уровень сложности
    private LocalDateTime playedAt;

    private static final DateTimeFormatter FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ── Конструкторы ─────────────────────────────────────────────────────────

    public GameResult() {
        this.playedAt = LocalDateTime.now();
    }

    public GameResult(String username, int score, int durationSec, int level) {
        this();
        this.username    = username;
        this.score       = score;
        this.durationSec = durationSec;
        this.level       = level;
    }

    // ── Геттеры/сеттеры ──────────────────────────────────────────────────────

    public int           getId()          { return id; }
    public void          setId(int id)    { this.id = id; }

    public String        getUsername()    { return username; }
    public void          setUsername(String u) { this.username = u; }

    public int           getScore()       { return score; }
    public void          setScore(int s)  { this.score = s; }

    public int           getDurationSec() { return durationSec; }
    public void          setDurationSec(int d) { this.durationSec = d; }

    public int           getLevel()       { return level; }
    public void          setLevel(int l)  { this.level = l; }

    public LocalDateTime getPlayedAt()    { return playedAt; }
    public void          setPlayedAt(LocalDateTime t) { this.playedAt = t; }

    // ── Форматирование ───────────────────────────────────────────────────────

    /** Сериализация в строку для записи в файл. */
    public String toFileString() {
        return String.join("|",
            username,
            String.valueOf(score),
            String.valueOf(durationSec),
            String.valueOf(level),
            playedAt.format(FORMATTER)
        );
    }

    /** Десериализация из строки файла. */
    public static GameResult fromFileString(String line) {
        String[] parts = line.split("\\|");
        if (parts.length < 5) throw new IllegalArgumentException("Bad format: " + line);
        GameResult r = new GameResult();
        r.username    = parts[0];
        r.score       = Integer.parseInt(parts[1]);
        r.durationSec = Integer.parseInt(parts[2]);
        r.level       = Integer.parseInt(parts[3]);
        r.playedAt    = LocalDateTime.parse(parts[4], FORMATTER);
        return r;
    }

    @Override
    public String toString() {
        return String.format("GameResult{user='%s', score=%d, duration=%ds, level=%d, at=%s}",
            username, score, durationSec, level, playedAt.format(FORMATTER));
    }
}
