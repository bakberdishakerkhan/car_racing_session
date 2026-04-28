package com.carracing.model;

import com.carracing.utils.Constants;

import java.awt.*;

/**
 * PlayerCar — машина под управлением игрока.
 * Наследует Car, добавляет:
 *  - горизонтальное управление (moveLeft / moveRight)
 *  - ограничение движения по полосам дороги
 *  - визуальный эффект (фары)
 */
public class PlayerCar extends Car {

    /** Горизонтальная скорость (управление влево-вправо). */
    private double horizontalSpeed;

    /** Флаги нажатых клавиш — обрабатываются в GameController. */
    private boolean movingLeft;
    private boolean movingRight;
    private boolean movingUp;
    private boolean movingDown;

    /** Счёт игрока, накапливается здесь для удобства. */
    private int score;

    /**
     * @param x начальная X (центр экрана)
     * @param y начальная Y (нижняя треть экрана)
     */
    public PlayerCar(double x, double y) {
        super(x, y,
              Constants.PLAYER_SPEED,
              Constants.PLAYER_CAR_WIDTH,
              Constants.PLAYER_CAR_HEIGHT,
              new Color(Constants.COLOR_PLAYER));
        this.horizontalSpeed = Constants.PLAYER_SPEED;
        this.score = 0;
    }

    // ── Movable: обновление позиции ──────────────────────────────────────────

    @Override
    public void move() {
        // Горизонтальное движение
        if (movingLeft)  x -= horizontalSpeed;
        if (movingRight) x += horizontalSpeed;
        // Вертикальное движение (игрок может уворачиваться вперёд/назад)
        if (movingUp   && y > Constants.ROAD_LEFT) y -= speed * 0.6;
        if (movingDown && y < Constants.WINDOW_HEIGHT - height - 10) y += speed * 0.6;

        // Ограничение: не выехать за пределы дороги
        if (x < Constants.ROAD_LEFT)
            x = Constants.ROAD_LEFT;
        if (x + width > Constants.ROAD_RIGHT)
            x = Constants.ROAD_RIGHT - width;
    }

    // ── Drawable: отрисовка ──────────────────────────────────────────────────

    @Override
    public void draw(Graphics2D g2d) {
        // Рисуем базовый корпус из Car
        drawBody(g2d);

        int ix = (int) x;
        int iy = (int) y;

        // Фары (спереди — снизу, т.к. машина едет вверх по экрану)
        g2d.setColor(new Color(255, 255, 150, 220));
        g2d.fillOval(ix + 5,          iy + height - 10, 10, 8);
        g2d.fillOval(ix + width - 15, iy + height - 10, 10, 8);

        // Номерной знак
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 8));
        g2d.drawString("P1", ix + 12, iy + height / 2 + 4);
    }

    // ── Управление клавишами ─────────────────────────────────────────────────

    public void setMovingLeft(boolean v)  { this.movingLeft  = v; }
    public void setMovingRight(boolean v) { this.movingRight = v; }
    public void setMovingUp(boolean v)    { this.movingUp    = v; }
    public void setMovingDown(boolean v)  { this.movingDown  = v; }

    // ── Счёт ─────────────────────────────────────────────────────────────────

    public int  getScore()          { return score; }
    public void addScore(int delta) { this.score += delta; }
    public void resetScore()        { this.score = 0; }

    /** Сбросить позицию и счёт в начальное состояние. */
    public void reset() {
        x     = Constants.PLAYER_START_X;
        y     = Constants.PLAYER_START_Y;
        speed = Constants.PLAYER_SPEED;
        score = 0;
        alive = true;
        movingLeft = movingRight = movingUp = movingDown = false;
    }
}
