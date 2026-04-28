package com.carracing.utils;

import com.carracing.model.GameResult;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * FileManager — утилита для работы с файлами результатов.
 * Работа с файлами (требование 3): сохранение и загрузка очков.
 */
public final class FileManager {

    private static final Path SCORES_PATH = Paths.get(Constants.SCORES_FILE);

    private FileManager() {}

    /**
     * Дописывает результат в конец файла scores.txt.
     *
     * @param result результат игры
     */
    public static void saveResult(GameResult result) {
        try {
            // CREATE + APPEND: создаём файл если нет, иначе дописываем
            Files.writeString(
                SCORES_PATH,
                result.toFileString() + System.lineSeparator(),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            );
            System.out.println("[FileManager] Saved: " + result);
        } catch (IOException e) {
            System.err.println("[FileManager] Cannot save result: " + e.getMessage());
        }
    }

    /**
     * Загружает все результаты из файла и сортирует по убыванию счёта.
     *
     * @return список результатов (пустой список при ошибке или отсутствии файла)
     */
    public static List<GameResult> loadResults() {
        List<GameResult> list = new ArrayList<>();

        if (!Files.exists(SCORES_PATH)) {
            return list; // файла ещё нет — не ошибка
        }

        try {
            List<String> lines = Files.readAllLines(SCORES_PATH);
            for (String line : lines) {
                if (line.isBlank()) continue;
                try {
                    list.add(GameResult.fromFileString(line));
                } catch (Exception e) {
                    System.err.println("[FileManager] Skipping bad line: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("[FileManager] Cannot load results: " + e.getMessage());
        }

        // Сортировка: лучший результат вверху
        list.sort(Comparator.comparingInt(GameResult::getScore).reversed());
        return list;
    }

    /**
     * Возвращает топ-N результатов из файла.
     *
     * @param n количество записей
     */
    public static List<GameResult> loadTopResults(int n) {
        List<GameResult> all = loadResults();
        return all.subList(0, Math.min(n, all.size()));
    }

    /**
     * Очищает файл результатов (для тестов).
     */
    public static void clearResults() {
        try {
            Files.deleteIfExists(SCORES_PATH);
        } catch (IOException e) {
            System.err.println("[FileManager] Cannot clear results: " + e.getMessage());
        }
    }
}
