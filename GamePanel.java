package com.carracing.view;

import com.carracing.controller.GameController;
import com.carracing.model.*;
import com.carracing.utils.Constants;

import javax.swing.*;
import java.awt.*;

/**
 * GamePanel — игровой холст.
 * Добавлена отрисовка соперника в мультиплеере и экрана ожидания.
 */
public class GamePanel extends JPanel {

    private final GameController controller;

    // Цвет машины соперника
    private static final Color OPPONENT_COLOR = new Color(0xFF9800);

    public GamePanel(GameController controller) {
        this.controller = controller;
        setPreferredSize(new Dimension(Constants.WINDOW_WIDTH, Constants.WINDOW_HEIGHT));
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
        setFocusable(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // ✅ Показываем экран ожидания ТОЛЬКО если состояние MENU или WAITING_MP без клиента
        if (controller.getState() == GameController.GameState.MENU) {
            g2d.dispose();
            return;
        }

        drawGrass(g2d);
        drawRoad(g2d);
        drawGameObjects(g2d);

        // Машина соперника (мультиплеер)
        if (controller.isMpMode()) {
            drawOpponent(g2d);
        }

        controller.getPlayer().draw(g2d);
        drawHUD(g2d);

        if (controller.getState() == GameController.GameState.PAUSED) {
            drawPauseOverlay(g2d);
        }

        g2d.dispose();
    }

    // ── Экран ожидания ────────────────────────────────────────────────────────

    private void drawWaitingScreen(Graphics2D g2d) {
        g2d.setColor(new Color(0x1A1A2E));
        g2d.fillRect(0, 0, Constants.WINDOW_WIDTH, Constants.WINDOW_HEIGHT);

        // Анимированные точки
        long dots = (System.currentTimeMillis() / 500) % 4;
        String dotsStr = ".".repeat((int) dots);

        g2d.setFont(new Font("Arial", Font.BOLD, 36));
        g2d.setColor(new Color(0xFFD700));
        drawCentered(g2d, "Waiting for opponent" + dotsStr,
                Constants.WINDOW_HEIGHT / 2 - 40);

        g2d.setFont(new Font("Arial", Font.PLAIN, 20));
        g2d.setColor(new Color(0xAAAAAA));
        drawCentered(g2d, "Share your IP address with another player",
                Constants.WINDOW_HEIGHT / 2 + 10);

        g2d.setFont(new Font("Arial", Font.PLAIN, 16));
        g2d.setColor(new Color(0x666688));
        drawCentered(g2d, "They should click  Join Game  and enter your IP",
                Constants.WINDOW_HEIGHT / 2 + 45);

        // Машинка (иконка)
        g2d.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 60));
        drawCentered(g2d, "\uD83C\uDFCE\uFE0F", Constants.WINDOW_HEIGHT / 2 - 110);
    }

    private void drawCentered(Graphics2D g2d, String text, int y) {
        FontMetrics fm = g2d.getFontMetrics();
        int x = (Constants.WINDOW_WIDTH - fm.stringWidth(text)) / 2;
        g2d.drawString(text, x, y);
    }

    // ── Фон и дорога ─────────────────────────────────────────────────────────

    private void drawGrass(Graphics2D g2d) {
        g2d.setColor(new Color(0x2D5A1B));
        g2d.fillRect(0, 0, Constants.ROAD_LEFT, Constants.WINDOW_HEIGHT);
        g2d.fillRect(Constants.ROAD_RIGHT, 0,
                Constants.WINDOW_WIDTH - Constants.ROAD_RIGHT, Constants.WINDOW_HEIGHT);

        g2d.setColor(new Color(0x1E4D0F));
        double off = controller.getRoadOffset();
        for (int y = 0; y < Constants.WINDOW_HEIGHT + 80; y += 80) {
            int yy = (int)((y + off * 2) % (Constants.WINDOW_HEIGHT + 80));
            g2d.fillRoundRect(20,  yy, 28, 48, 8, 8);
            g2d.fillRoundRect(Constants.ROAD_RIGHT + 52, yy, 28, 48, 8, 8);
        }
    }

    private void drawRoad(Graphics2D g2d) {
        g2d.setColor(new Color(0x3C3C3C));
        g2d.fillRect(Constants.ROAD_LEFT, 0, Constants.ROAD_WIDTH, Constants.WINDOW_HEIGHT);

        g2d.setColor(Color.WHITE);
        g2d.fillRect(Constants.ROAD_LEFT - 5, 0, 5, Constants.WINDOW_HEIGHT);
        g2d.fillRect(Constants.ROAD_RIGHT,    0, 5, Constants.WINDOW_HEIGHT);

        g2d.setColor(new Color(255, 255, 255, 160));
        double offset = controller.getRoadOffset();
        for (int lane = 1; lane < Constants.LANE_COUNT; lane++) {
            int laneX = Constants.ROAD_LEFT + lane * Constants.LANE_WIDTH;
            for (double y = -40 + (offset % 40); y < Constants.WINDOW_HEIGHT + 40; y += 40) {
                g2d.fillRect(laneX - 1, (int) y, 2, 22);
            }
        }
    }

    // ── Игровые объекты ───────────────────────────────────────────────────────

    private void drawGameObjects(Graphics2D g2d) {
        synchronized (controller.getBonuses())   { controller.getBonuses().forEach(b -> b.draw(g2d)); }
        synchronized (controller.getObstacles()) { controller.getObstacles().forEach(o -> o.draw(g2d)); }
        synchronized (controller.getEnemies())   { controller.getEnemies().forEach(e -> e.draw(g2d)); }
    }

    // ── Соперник (мультиплеер) ────────────────────────────────────────────────

    private void drawOpponent(Graphics2D g2d) {
        double ox = controller.getOpponentX();
        double oy = controller.getOpponentY();

        System.out.println("[GamePanel] Drawing opponent at: " + ox + ", " + oy);

        if (ox < 0 || oy < 0) {
            // Соперник еще не появился
            return;
        }

        int ix = (int) ox;
        int iy = (int) oy;
        int w  = Constants.PLAYER_CAR_WIDTH;
        int h  = Constants.PLAYER_CAR_HEIGHT;

        if (controller.isOpponentDead()) {
            // Рисуем крест вместо машины
            g2d.setColor(new Color(255, 68, 68, 160));
            g2d.setFont(new Font("Arial", Font.BOLD, 28));
            g2d.drawString("✕", ix + 6, iy + h / 2 + 10);
            return;
        }

        // Корпус соперника
        g2d.setColor(OPPONENT_COLOR);
        g2d.fillRoundRect(ix, iy, w, h, 10, 10);
        g2d.setColor(OPPONENT_COLOR.darker());
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRoundRect(ix, iy, w, h, 10, 10);

        // Стекло
        g2d.setColor(new Color(150, 200, 255, 160));
        g2d.fillRoundRect(ix + 6, iy + 8, w - 12, 18, 6, 6);

        // Колёса
        g2d.setColor(Color.BLACK);
        g2d.fillRoundRect(ix - 5,     iy + 10,      10, 18, 4, 4);
        g2d.fillRoundRect(ix + w - 5, iy + 10,      10, 18, 4, 4);
        g2d.fillRoundRect(ix - 5,     iy + h - 28,  10, 18, 4, 4);
        g2d.fillRoundRect(ix + w - 5, iy + h - 28,  10, 18, 4, 4);

        // Метка P2
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 8));
        String label = controller.getOpponentName().isEmpty() ? "P2" : controller.getOpponentName();
        g2d.drawString(label, ix + 12, iy + h / 2 + 4);

        // Имя и очки над машиной
        String opName = controller.getOpponentName();
        if (!opName.isEmpty()) {
            g2d.setFont(new Font("Arial", Font.BOLD, 11));
            g2d.setColor(new Color(0xFFD700));
            String info = opName + " " + controller.getOpponentScore();
            g2d.drawString(info, ix - 5, iy - 5);
        }
    }

    // ── HUD ───────────────────────────────────────────────────────────────────

    private void drawHUD(Graphics2D g2d) {
        g2d.setColor(new Color(0, 0, 0, 175));
        g2d.fillRect(0, 0, Constants.WINDOW_WIDTH, 55);
        g2d.setColor(new Color(0xFFD700));
        g2d.fillRect(0, 55, Constants.WINDOW_WIDTH, 2);

        // Счёт
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.setColor(new Color(0xAAAAAA));
        g2d.drawString("SCORE", 165, 20);
        g2d.setFont(new Font("Arial", Font.BOLD, 24));
        g2d.setColor(new Color(0xFFD700));
        g2d.drawString(String.valueOf(controller.getPlayer().getScore()), 165, 46);

        // Время
        long sec = controller.getElapsedSec();
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.setColor(new Color(0xAAAAAA));
        g2d.drawString("TIME", 355, 20);
        g2d.setFont(new Font("Arial", Font.BOLD, 24));
        g2d.setColor(new Color(0x90EE90));
        g2d.drawString(String.format("%02d:%02d", sec / 60, sec % 60), 350, 46);

        // Уровень
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.setColor(new Color(0xAAAAAA));
        g2d.drawString("LEVEL", 530, 20);
        g2d.setFont(new Font("Arial", Font.BOLD, 24));
        g2d.setColor(new Color(0xFF8C00));
        g2d.drawString(String.valueOf(controller.getDiffLevel()), 537, 46);

        // Мультиплеер: счёт соперника справа
        if (controller.isMpMode()) {
            String opName = controller.getOpponentName().isEmpty()
                    ? "Opponent" : controller.getOpponentName();
            g2d.setFont(new Font("Arial", Font.BOLD, 13));
            g2d.setColor(new Color(0xAAAAAA));
            g2d.drawString(opName + ":", 620, 20);
            g2d.setFont(new Font("Arial", Font.BOLD, 20));
            g2d.setColor(OPPONENT_COLOR);
            g2d.drawString(String.valueOf(controller.getOpponentScore()), 630, 44);

            if (controller.isOpponentDead()) {
                g2d.setFont(new Font("Arial", Font.BOLD, 12));
                g2d.setColor(new Color(0xF44336));
                g2d.drawString("CRASHED!", 618, 56);
            }
        }

        // Подсказки
        g2d.setFont(new Font("Arial", Font.PLAIN, 11));
        g2d.setColor(new Color(0x777777));
        g2d.drawString("P=Pause  M=Mute", 10, 20);
        g2d.drawString("WASD/Arrows", 10, 38);
    }

    private void drawPauseOverlay(Graphics2D g2d) {
        g2d.setColor(new Color(0, 0, 0, 140));
        g2d.fillRect(0, 0, Constants.WINDOW_WIDTH, Constants.WINDOW_HEIGHT);
        g2d.setFont(new Font("Arial", Font.BOLD, 60));
        g2d.setColor(Color.WHITE);
        drawCentered(g2d, "PAUSED", Constants.WINDOW_HEIGHT / 2 - 20);
        g2d.setFont(new Font("Arial", Font.PLAIN, 22));
        g2d.setColor(new Color(0xAAAAAA));
        drawCentered(g2d, "Press P to resume", Constants.WINDOW_HEIGHT / 2 + 35);
    }
}
