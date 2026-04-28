package com.carracing.model;

import com.carracing.interfaces.Drawable;
import com.carracing.interfaces.Movable;
import com.carracing.utils.Constants;

import java.awt.*;
import java.awt.geom.Rectangle2D;

/**
 * Абстрактный базовый класс Car.
 * Реализует интерфейсы Movable и Drawable.
 * Наследники: PlayerCar, EnemyCar.
 *
 * ООП: инкапсуляция через private/protected поля,
 *       полиморфизм через abstract-метод draw().
 */
public abstract class Car implements Movable, Drawable {

    // ── Инкапсулированные поля ───────────────────────────────────────────────
    protected double x;
    protected double y;
    protected double speed;
    protected int    width;
    protected int    height;
    protected Color  color;
    protected boolean alive; // false = машина уничтожена

    /**
     * Конструктор базового класса.
     *
     * @param x      начальная координата X
     * @param y      начальная координата Y
     * @param speed  начальная скорость
     * @param width  ширина машины
     * @param height высота машины
     * @param color  цвет машины
     */
    protected Car(double x, double y, double speed, int width, int height, Color color) {
        this.x      = x;
        this.y      = y;
        this.speed  = speed;
        this.width  = width;
        this.height = height;
        this.color  = color;
        this.alive  = true;
    }

    // ── Movable ──────────────────────────────────────────────────────────────

    @Override public double getX()         { return x; }
    @Override public double getY()         { return y; }
    @Override public void   setX(double x) { this.x = x; }
    @Override public void   setY(double y) { this.y = y; }
    @Override public double getSpeed()     { return speed; }

    // ── Drawable ─────────────────────────────────────────────────────────────

    @Override public int getWidth()  { return width; }
    @Override public int getHeight() { return height; }

    /**
     * draw() — абстрактный: каждый подкласс рисует себя по-своему.
     * Полиморфизм в действии.
     */
    @Override
    public abstract void draw(Graphics2D g2d);

    // ── Вспомогательные методы ───────────────────────────────────────────────

    /**
     * Возвращает прямоугольник коллизии.
     * Используется в GameController для проверки столкновений.
     */
    public Rectangle2D getBounds() {
        return new Rectangle2D.Double(x, y, width, height);
    }

    /**
     * Рисует базовый корпус машины (кузов + окна + колёса).
     * Вспомогательный метод, который вызывают подклассы.
     */
    protected void drawBody(Graphics2D g2d) {
        int ix = (int) x;
        int iy = (int) y;

        // Корпус
        g2d.setColor(color);
        g2d.fillRoundRect(ix, iy, width, height, 10, 10);

        // Контур
        g2d.setColor(color.darker());
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRoundRect(ix, iy, width, height, 10, 10);

        // Лобовое стекло (верх)
        g2d.setColor(new Color(150, 200, 255, 180));
        g2d.fillRoundRect(ix + 6, iy + 8, width - 12, 18, 6, 6);

        // Заднее стекло (низ)
        g2d.setColor(new Color(150, 200, 255, 130));
        g2d.fillRoundRect(ix + 6, iy + height - 26, width - 12, 16, 6, 6);

        // Колёса
        g2d.setColor(Color.BLACK);
        g2d.fillRoundRect(ix - 5,         iy + 10,          10, 18, 4, 4); // лев-перед
        g2d.fillRoundRect(ix + width - 5, iy + 10,          10, 18, 4, 4); // прав-перед
        g2d.fillRoundRect(ix - 5,         iy + height - 28, 10, 18, 4, 4); // лев-зад
        g2d.fillRoundRect(ix + width - 5, iy + height - 28, 10, 18, 4, 4); // прав-зад
    }

    // ── Геттеры/сеттеры ──────────────────────────────────────────────────────

    public boolean isAlive()           { return alive; }
    public void    setAlive(boolean a) { this.alive = a; }
    public void    setSpeed(double s)  { this.speed = s; }
    public Color   getColor()          { return color; }
}
