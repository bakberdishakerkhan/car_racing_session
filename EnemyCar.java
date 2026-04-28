package com.carracing.model;

import com.carracing.utils.Constants;

import java.awt.*;
import java.util.Random;

/**
 * EnemyCar — вражеская машина (NPC), движется сверху вниз.
 * Наследует Car.
 * Спавнится на случайной полосе и движется по ней.
 */
public class EnemyCar extends Car {

    private static final Random RANDOM = new Random();

    /** Полоса (0, 1, 2), на которой едет враг. */
    private final int lane;

    /** Уникальный ID врага для отладки. */
    private final int id;
    private static int idCounter = 0;

    /** Даёт ли этот враг очки (защита от двойного зачисления). */
    private boolean scored = false;

    /**
     * Создаёт врага на случайной полосе, выше экрана.
     *
     * @param speed текущая скорость игры (увеличивается со временем)
     */
    public EnemyCar(double speed) {
        super(
            calculateLaneX(RANDOM.nextInt(Constants.LANE_COUNT)),
            -(Constants.ENEMY_CAR_HEIGHT + RANDOM.nextInt(100)),
            speed,
            Constants.ENEMY_CAR_WIDTH,
            Constants.ENEMY_CAR_HEIGHT,
            randomEnemyColor()
        );
        this.lane = RANDOM.nextInt(Constants.LANE_COUNT);
        this.id   = ++idCounter;
        // Пересчитываем X по полосе
        this.x = calculateLaneX(this.lane);
    }

    /** X-координата левого края полосы. */
    private static double calculateLaneX(int lane) {
        return Constants.ROAD_LEFT + lane * Constants.LANE_WIDTH
               + (Constants.LANE_WIDTH - Constants.ENEMY_CAR_WIDTH) / 2.0;
    }

    /** Случайный цвет врага из набора "агрессивных" цветов. */
    private static Color randomEnemyColor() {
        Color[] colors = {
            new Color(0xF44336), // красный
            new Color(0xE91E63), // розовый
            new Color(0x9C27B0), // фиолетовый
            new Color(0xFF5722), // оранжево-красный
        };
        return colors[RANDOM.nextInt(colors.length)];
    }

    // ── Movable ──────────────────────────────────────────────────────────────

    @Override
    public void move() {
        // Враги движутся вниз (к игроку)
        y += speed;
    }

    // ── Drawable ─────────────────────────────────────────────────────────────

    @Override
    public void draw(Graphics2D g2d) {
        drawBody(g2d);

        int ix = (int) x;
        int iy = (int) y;

        // Фары врага (спереди — сверху)
        g2d.setColor(new Color(255, 50, 50, 200));
        g2d.fillOval(ix + 5,          iy + 4, 10, 7);
        g2d.fillOval(ix + width - 15, iy + 4, 10, 7);

        // ID на кузове (для отладки/дизайна)
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 8));
        g2d.drawString("E" + id, ix + 11, iy + height / 2 + 4);
    }

    // ── Геттеры ───────────────────────────────────────────────────────────────

    /** true, если машина уехала за нижний край экрана. */
    public boolean isOffScreen() {
        return y > Constants.WINDOW_HEIGHT + height;
    }

    public int  getLane()         { return lane; }
    public boolean isScored()     { return scored; }
    public void    setScored(boolean s) { this.scored = s; }
}
