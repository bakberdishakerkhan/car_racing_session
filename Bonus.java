package com.carracing.model;

import com.carracing.interfaces.Drawable;
import com.carracing.interfaces.Movable;
import com.carracing.utils.Constants;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * Bonus — подбираемый бонус на дороге (монета, звезда, щит).
 * Collections: хранится в ArrayList<Bonus> в GameController.
 */
public class Bonus implements Movable, Drawable {

    private static final Random RANDOM = new Random();

    private double x;
    private double y;
    private final double speed;
    private final int size;
    private boolean collected;

    public enum BonusType { COIN, STAR, SHIELD }

    private final BonusType type;
    private final int scoreValue;

    /** Фаза анимации (пульсация). */
    private float animPhase = 0f;

    public Bonus(double gameSpeed) {
        this.size      = Constants.BONUS_SIZE;
        this.speed     = gameSpeed * 0.7;
        this.collected = false;
        this.type      = BonusType.values()[RANDOM.nextInt(BonusType.values().length)];

        // Очки зависят от типа
        this.scoreValue = switch (type) {
            case COIN   -> Constants.BONUS_SCORE;
            case STAR   -> Constants.BONUS_SCORE * 2;
            case SHIELD -> 0; // не очки — защита (упрощённо: тоже даём очки)
        };

        int maxX = Constants.ROAD_RIGHT  - size;
        int minX = Constants.ROAD_LEFT;
        this.x = minX + RANDOM.nextInt(maxX - minX);
        this.y = -(size + RANDOM.nextInt(60));
    }

    // ── Movable ──────────────────────────────────────────────────────────────

    @Override public void   move()         { y += speed; animPhase += 0.15f; }
    @Override public double getX()         { return x; }
    @Override public double getY()         { return y; }
    @Override public void   setX(double x) { this.x = x; }
    @Override public void   setY(double y) { this.y = y; }
    @Override public double getSpeed()     { return speed; }

    // ── Drawable ─────────────────────────────────────────────────────────────

    @Override public int getWidth()  { return size; }
    @Override public int getHeight() { return size; }

    @Override
    public void draw(Graphics2D g2d) {
        if (collected) return;

        int ix = (int) x;
        int iy = (int) y;

        // Пульсирующее свечение
        float pulse = (float)(0.7 + 0.3 * Math.sin(animPhase));
        int glowAlpha = (int)(150 * pulse);

        switch (type) {
            case COIN -> {
                g2d.setColor(new Color(255, 215, 0, glowAlpha));
                g2d.fillOval(ix - 4, iy - 4, size + 8, size + 8);
                g2d.setColor(new Color(255, 215, 0));
                g2d.fillOval(ix, iy, size, size);
                g2d.setColor(new Color(200, 160, 0));
                g2d.setStroke(new BasicStroke(2));
                g2d.drawOval(ix, iy, size, size);
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 10));
                g2d.drawString("$", ix + 9, iy + 20);
            }
            case STAR -> {
                g2d.setColor(new Color(255, 235, 59, glowAlpha));
                g2d.fillOval(ix - 5, iy - 5, size + 10, size + 10);
                drawStar(g2d, ix + size / 2, iy + size / 2, size / 2 - 2, size / 4,
                         new Color(255, 235, 59));
            }
            case SHIELD -> {
                g2d.setColor(new Color(33, 150, 243, glowAlpha));
                g2d.fillOval(ix - 4, iy - 4, size + 8, size + 8);
                g2d.setColor(new Color(33, 150, 243));
                int[] xs = { ix + size/2, ix, ix + 2, ix + size - 2, ix + size };
                int[] ys = { iy + size,   iy + size/3, iy, iy, iy + size/3 };
                g2d.fillPolygon(xs, ys, 5);
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 11));
                g2d.drawString("★", ix + 8, iy + 22);
            }
        }
    }

    /** Рисует звезду с n лучами. */
    private void drawStar(Graphics2D g2d, int cx, int cy, int outerR, int innerR, Color c) {
        int n = 5;
        int[] xs = new int[n * 2];
        int[] ys = new int[n * 2];
        for (int i = 0; i < n * 2; i++) {
            double angle = Math.PI / n * i - Math.PI / 2;
            double r     = (i % 2 == 0) ? outerR : innerR;
            xs[i] = (int)(cx + r * Math.cos(angle));
            ys[i] = (int)(cy + r * Math.sin(angle));
        }
        g2d.setColor(c);
        g2d.fillPolygon(xs, ys, n * 2);
        g2d.setColor(c.darker());
        g2d.setStroke(new BasicStroke(1));
        g2d.drawPolygon(xs, ys, n * 2);
    }

    // ── Геттеры/сеттеры ──────────────────────────────────────────────────────

    public Rectangle2D getBounds() {
        return new Rectangle2D.Double(x + 3, y + 3, size - 6, size - 6);
    }

    public boolean isOffScreen()  { return y > Constants.WINDOW_HEIGHT + size; }
    public boolean isCollected()  { return collected; }
    public void    collect()      { this.collected = true; }
    public int     getScoreValue() { return scoreValue; }
    public BonusType getType()    { return type; }
}
