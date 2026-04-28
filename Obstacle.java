package com.carracing.model;

import com.carracing.interfaces.Drawable;
import com.carracing.interfaces.Movable;
import com.carracing.utils.Constants;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * Obstacle — статическое препятствие на дороге (камень, яма, конус).
 * Реализует Movable (медленно движется вниз) и Drawable.
 */
public class Obstacle implements Movable, Drawable {

    private static final Random RANDOM = new Random();

    private double x;
    private double y;
    private final double speed;
    private final int size;
    private final ObstacleType type;

    public enum ObstacleType { ROCK, CONE, OIL_SPILL }

    public Obstacle(double gameSpeed) {
        this.size  = Constants.OBSTACLE_SIZE;
        this.speed = gameSpeed * 0.8; // чуть медленнее врагов
        this.type  = ObstacleType.values()[RANDOM.nextInt(ObstacleType.values().length)];

        // Случайная позиция в пределах дороги
        int maxX = Constants.ROAD_RIGHT  - size;
        int minX = Constants.ROAD_LEFT;
        this.x = minX + RANDOM.nextInt(maxX - minX);
        this.y = -(size + RANDOM.nextInt(80));
    }

    // ── Movable ──────────────────────────────────────────────────────────────

    @Override public void   move()         { y += speed; }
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
        int ix = (int) x;
        int iy = (int) y;

        switch (type) {
            case ROCK -> {
                g2d.setColor(new Color(0x78909C));
                g2d.fillOval(ix, iy, size, size);
                g2d.setColor(new Color(0x546E7A));
                g2d.setStroke(new BasicStroke(2));
                g2d.drawOval(ix, iy, size, size);
                // Блик
                g2d.setColor(new Color(255, 255, 255, 80));
                g2d.fillOval(ix + 6, iy + 6, 10, 8);
            }
            case CONE -> {
                // Конус безопасности
                int[] xs = { ix + size / 2, ix, ix + size };
                int[] ys = { iy,             iy + size, iy + size };
                g2d.setColor(new Color(Constants.COLOR_OBSTACLE));
                g2d.fillPolygon(xs, ys, 3);
                g2d.setColor(Color.WHITE);
                // Полоска на конусе
                g2d.fillRect(ix + 6, iy + size / 2, size - 12, 5);
            }
            case OIL_SPILL -> {
                g2d.setColor(new Color(30, 30, 30, 200));
                g2d.fillOval(ix, iy + size / 4, size, size / 2);
                g2d.setColor(new Color(0, 100, 150, 120));
                g2d.fillOval(ix + 5, iy + size / 4 + 3, size - 10, size / 4);
            }
        }
    }

    /** Прямоугольник коллизии. */
    public Rectangle2D getBounds() {
        return new Rectangle2D.Double(x + 4, y + 4, size - 8, size - 8);
    }

    /** true, если уехало за нижний край. */
    public boolean isOffScreen() {
        return y > Constants.WINDOW_HEIGHT + size;
    }

    public ObstacleType getType() { return type; }
}
