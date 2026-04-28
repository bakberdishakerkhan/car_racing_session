package com.carracing.controller;

import com.carracing.model.PlayerCar;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/**
 * InputHandler — обработчик клавиатурного ввода.
 * Подписывается на KeyEvents панели и передаёт команды PlayerCar.
 *
 * Поддерживаемые клавиши:
 *   Стрелки: ←→↑↓
 *   WASD: W A S D
 *   Пауза: P / Escape
 *   Звук: M
 */
public class InputHandler extends KeyAdapter {

    private final GameController controller;

    public InputHandler(GameController controller) {
        this.controller = controller;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        PlayerCar player = controller.getPlayer();
        if (player == null) return;

        switch (e.getKeyCode()) {
            // Движение влево
            case KeyEvent.VK_LEFT,  KeyEvent.VK_A -> player.setMovingLeft(true);
            // Движение вправо
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> player.setMovingRight(true);
            // Движение вперёд (вверх по экрану)
            case KeyEvent.VK_UP,    KeyEvent.VK_W -> player.setMovingUp(true);
            // Движение назад (вниз)
            case KeyEvent.VK_DOWN,  KeyEvent.VK_S -> player.setMovingDown(true);
            // Пауза
            case KeyEvent.VK_P, KeyEvent.VK_ESCAPE -> controller.togglePause();
            // Мьют звука
            case KeyEvent.VK_M -> {
                com.carracing.utils.SoundManager.setMuted(
                    !com.carracing.utils.SoundManager.isMuted());
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        PlayerCar player = controller.getPlayer();
        if (player == null) return;

        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT,  KeyEvent.VK_A -> player.setMovingLeft(false);
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> player.setMovingRight(false);
            case KeyEvent.VK_UP,    KeyEvent.VK_W -> player.setMovingUp(false);
            case KeyEvent.VK_DOWN,  KeyEvent.VK_S -> player.setMovingDown(false);
        }
    }
}
