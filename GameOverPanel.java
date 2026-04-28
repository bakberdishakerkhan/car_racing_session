package com.carracing.view;

import com.carracing.model.GameResult;
import com.carracing.utils.FileManager;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * GameOverPanel — экран конца игры.
 * GUI (требование 7): Game Over с итогами + топ из файла.
 */
public class GameOverPanel extends JPanel {

    private final MainFrame mainFrame;

    private JLabel    scoreLabel;
    private JLabel    timeLabel;
    private JLabel    levelLabel;
    private JTextArea localTopArea;

    public GameOverPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new GridBagLayout());
        setBackground(new Color(0x1A1A2E));
        buildUI();
    }

    private void buildUI() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets  = new Insets(10, 20, 10, 20);
        gbc.gridx   = 0;
        gbc.fill    = GridBagConstraints.HORIZONTAL;
        gbc.anchor  = GridBagConstraints.CENTER;

        // Заголовок
        JLabel title = new JLabel("\uD83D\uDCA5  GAME OVER", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 48));
        title.setForeground(new Color(0xF44336));
        gbc.gridy = 0;
        add(title, gbc);

        // Блок результатов
        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 20, 0));
        statsPanel.setOpaque(false);

        scoreLabel = makeStatLabel("0", "SCORE", new Color(0xFFD700));
        timeLabel  = makeStatLabel("0:00", "TIME",  new Color(0x90EE90));
        levelLabel = makeStatLabel("1",   "LEVEL", new Color(0xFF8C00));

        statsPanel.add(scoreLabel);
        statsPanel.add(timeLabel);
        statsPanel.add(levelLabel);

        gbc.gridy = 1;
        add(statsPanel, gbc);

        // Топ из файла
        JLabel topTitle = new JLabel("── Local Top Scores ──", SwingConstants.CENTER);
        topTitle.setForeground(new Color(0x888888));
        topTitle.setFont(new Font("Arial", Font.ITALIC, 15));
        gbc.gridy = 2;
        add(topTitle, gbc);

        localTopArea = new JTextArea(6, 32);
        localTopArea.setEditable(false);
        localTopArea.setOpaque(true);
        localTopArea.setBackground(new Color(0x0F3460));
        localTopArea.setForeground(Color.WHITE);
        localTopArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        localTopArea.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JScrollPane sp = new JScrollPane(localTopArea);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0x2196F3), 1));
        gbc.gridy = 3;
        add(sp, gbc);

        // Кнопки
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        btnRow.setOpaque(false);

        JButton retryBtn = makeBtn("\u25B6  Play Again", new Color(0x4CAF50));
        retryBtn.addActionListener(e -> mainFrame.retryGame());
        btnRow.add(retryBtn);

        JButton lbBtn = makeBtn("\uD83C\uDFC6  Leaderboard", new Color(0x2196F3));
        lbBtn.addActionListener(e -> mainFrame.showLeaderboard());
        btnRow.add(lbBtn);

        JButton menuBtn = makeBtn("\u2630  Main Menu", new Color(0x607D8B));
        menuBtn.addActionListener(e -> mainFrame.showMenu());
        btnRow.add(menuBtn);

        gbc.gridy = 4;
        add(btnRow, gbc);
    }

    /**
     * Обновить данные — с результатом мультиплеера.
     */
    public void update(int score, long durationSec, String mpResult) {
        if (mpResult != null && !mpResult.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "<html><pre>" + mpResult + "</pre></html>",
                "\uD83C\uDFC6 Match Result", JOptionPane.INFORMATION_MESSAGE);
        }
        update(score, durationSec);
    }

    /**
     * Обновить данные панели перед показом.
     * Вызывается из MainFrame.showGameOver().
     */
    public void update(int score, long durationSec) {
        scoreLabel.setText("<html><center><span style='font-size:28px;color:#FFD700'>"
            + score + "</span><br><small style='color:#aaaaaa'>SCORE</small></center></html>");
        timeLabel.setText("<html><center><span style='font-size:28px;color:#90EE90'>"
            + String.format("%02d:%02d", durationSec / 60, durationSec % 60)
            + "</span><br><small style='color:#aaaaaa'>TIME</small></center></html>");

        // Загружаем топ-6 из файла (требование 3 — загрузка)
        List<GameResult> top = FileManager.loadTopResults(6);
        StringBuilder sb = new StringBuilder();
        int rank = 1;
        for (GameResult r : top) {
            sb.append(String.format("  %d. %-14s %7d pts%n",
                rank++, r.getUsername(), r.getScore()));
        }
        if (top.isEmpty()) {
            sb.append("\n  No records yet. Be the first!");
        }
        localTopArea.setText(sb.toString());
        localTopArea.setCaretPosition(0);
    }

    /** Создаёт статистический лейбл (число + подпись). */
    private JLabel makeStatLabel(String value, String label, Color color) {
        JLabel lbl = new JLabel(
            "<html><center>"
            + "<span style='font-size:28px;color:" + toHex(color) + "'>" + value + "</span>"
            + "<br><small style='color:#aaaaaa'>" + label + "</small>"
            + "</center></html>",
            SwingConstants.CENTER
        );
        lbl.setOpaque(true);
        lbl.setBackground(new Color(0x0F3460));
        lbl.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color.darker(), 1),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));
        return lbl;
    }

    private String toHex(Color c) {
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    private JButton makeBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 16));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(170, 46));
        btn.setOpaque(true);

        Color hover = bg.darker();
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(hover);
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }
}
