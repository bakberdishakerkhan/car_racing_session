package com.carracing.interfaces;

/**
 * Интерфейс Movable — контракт для всех объектов, способных перемещаться.
 * Полиморфизм: PlayerCar, EnemyCar и Obstacle реализуют этот интерфейс.
 */
public interface Movable {

    /** Обновить позицию объекта (вызывается каждый тик игрового цикла). */
    void move();

    /** Получить текущую координату X. */
    double getX();

    /** Получить текущую координату Y. */
    double getY();

    /** Установить координату X. */
    void setX(double x);

    /** Установить координату Y. */
    void setY(double y);

    /** Получить скорость объекта. */
    double getSpeed();
}
