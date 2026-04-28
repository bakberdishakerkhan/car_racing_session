package com.carracing;

import com.carracing.view.MainFrame;

import javax.swing.*;

/**
 * Main — точка входа приложения.
 *
 * Swing требует, чтобы весь UI создавался в Event Dispatch Thread (EDT).
 * SwingUtilities.invokeLater() гарантирует это.
 *
 * Запуск:
 *   mvn package
 *   java -jar target/CarRacingGame-1.0-SNAPSHOT-jar-with-dependencies.jar
 *
 * Для запуска только сервера:
 *   java -cp target/... com.carracing.network.GameServer
 */
public class Main {

    public static void main(String[] args) {
        // Системный Look & Feel (Windows / macOS / Linux native)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Metal L&F по умолчанию — не критично
            System.err.println("[Main] Look&Feel fallback: " + e.getMessage());
        }

        System.out.println("========================================");
        System.out.println("     CAR RACING GAME  v1.0");
        System.out.println("     Java " + System.getProperty("java.version"));
        System.out.println("========================================");

        // Запуск GUI строго в EDT
        SwingUtilities.invokeLater(() -> {
            try {
                new MainFrame();
                System.out.println("[Main] GUI started successfully.");
            } catch (Exception e) {
                System.err.println("[Main] Fatal error: " + e.getMessage());
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                    "Failed to start the game:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
