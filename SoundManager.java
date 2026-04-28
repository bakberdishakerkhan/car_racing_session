package com.carracing.utils;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * SoundManager — генератор процедурных звуков через javax.sound.
 * Не требует внешних аудиофайлов: звуки генерируются программно.
 */
public final class SoundManager {

    private static boolean muted = false;

    /** Кэш клипов. */
    private static final Map<String, byte[]> CACHE = new HashMap<>();

    private SoundManager() {}

    /**
     * Воспроизводит звуковой эффект в отдельном потоке.
     *
     * @param type тип звука: "beep", "crash", "bonus", "engine"
     */
    public static void play(String type) {
        if (muted) return;
        Thread t = new Thread(() -> {
            try {
                byte[] data = generateTone(type);
                AudioFormat fmt = new AudioFormat(44100, 16, 1, true, false);
                DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
                if (!AudioSystem.isLineSupported(info)) return;
                try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                    line.open(fmt);
                    line.start();
                    line.write(data, 0, data.length);
                    line.drain();
                }
            } catch (Exception e) {
                // Звук не критичен — молча игнорируем
            }
        }, "sound-" + type);
        t.setDaemon(true);
        t.start();
    }

    /**
     * Генерирует PCM-данные тона.
     * Частота и длительность зависят от типа звука.
     */
    private static byte[] generateTone(String type) {
        int    sampleRate = 44100;
        double freq;
        int    durationMs;
        double volume;

        switch (type) {
            case "crash"  -> { freq = 80;   durationMs = 400; volume = 0.9; }
            case "bonus"  -> { freq = 880;  durationMs = 150; volume = 0.6; }
            case "engine" -> { freq = 120;  durationMs = 80;  volume = 0.3; }
            default       -> { freq = 440;  durationMs = 100; volume = 0.5; }
        }

        int samples = sampleRate * durationMs / 1000;
        byte[] buf  = new byte[samples * 2];

        for (int i = 0; i < samples; i++) {
            // Синусоида с экспоненциальным затуханием
            double decay = Math.exp(-3.0 * i / samples);
            double val   = volume * decay * Math.sin(2 * Math.PI * freq * i / sampleRate);
            short  s     = (short)(val * Short.MAX_VALUE);
            buf[2 * i]     = (byte)(s & 0xFF);
            buf[2 * i + 1] = (byte)(s >> 8 & 0xFF);
        }
        return buf;
    }

    public static void setMuted(boolean m) { muted = m; }
    public static boolean isMuted()        { return muted; }
}
