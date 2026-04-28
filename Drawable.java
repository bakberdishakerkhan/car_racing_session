package com.carracing.interfaces;

import java.awt.Graphics2D;

/**
 * Интерфейс Drawable — контракт для всех объектов, которые можно отрисовать.
 * Реализуется всеми визуальными игровыми сущностями.
 */
public interface Drawable {

    /**
     * Отрисовать объект на переданном графическом контексте.
     *
     * @param g2d графический контекст Java2D
     */
    void draw(Graphics2D g2d);

    /** Получить ширину объекта в пикселях. */
    int getWidth();

    /** Получить высоту объекта в пикселях. */
    int getHeight();
}
