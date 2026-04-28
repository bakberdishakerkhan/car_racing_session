package com.carracing.view;

import com.carracing.database.PlayerDAO;
import com.carracing.model.GameResult;
import com.carracing.utils.FileManager;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.List;

/**
 * LeaderboardPanel — таблица лидеров.
 * GUI (требование 7): отображает топ из БД и из локального файла.
 *
 * Две вкладки:
 *   1. Database  — топ из MySQL через PlayerDAO
 *   2. Local File — топ из scores.txt через FileManager
 */
public class LeaderboardPanel extends JPanel {

    private final MainFrame mainFrame;
    private final PlayerDAO dao;

    public LeaderboardPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.dao       = new PlayerDAO();
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(0x1A1A2E));
        setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        buildUI();
    }

    private void buildUI() {
        // ── Заголовок ────────────────────────────────────────────────────────
        JLabel title = new JLabel("\uD83C\uDFC6  LEADERBOARD", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 38));
        title.setForeground(new Color(0xFFD700));
        title.setBorder(BorderFactory.createEmptyBorder(20, 0, 14, 0));
        title.setOpaque(true);
        title.setBackground(new Color(0x0F3460));
        add(title, BorderLayout.NORTH);

        // ── Вкладки ──────────────────────────────────────────────────────────
        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setBackground(new Color(0x16213E));
        tabs.setForeground(Color.WHITE);
        tabs.setFont(new Font("Arial", Font.BOLD, 15));
        tabs.setFocusable(false);

        tabs.addTab("\uD83D\uDDC4  Database Top-10",  buildDBTab());
        tabs.addTab("\uD83D\uDCDD  Local File Top",   buildLocalTab());

        add(tabs, BorderLayout.CENTER);

        // ── Нижние кнопки ────────────────────────────────────────────────────
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 8));
        bottom.setBackground(new Color(0x1A1A2E));

        JButton backBtn = makeBtn("\u2190  Main Menu",  new Color(0x607D8B));
        backBtn.addActionListener(e -> mainFrame.showMenu());
        bottom.add(backBtn);

        JButton refreshBtn = makeBtn("\u21BA  Refresh", new Color(0x2196F3));
        refreshBtn.addActionListener(e -> {
            // Просто пересоздаём панель через MainFrame
            mainFrame.showLeaderboard();
        });
        bottom.add(refreshBtn);

        add(bottom, BorderLayout.SOUTH);
    }

    // ── Вкладка: БД ──────────────────────────────────────────────────────────

    private JScrollPane buildDBTab() {
        String[] columns = { "#", "Player", "Best Score", "Date" };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        List<GameResult> top = dao.getTopPlayers();

        if (top.isEmpty()) {
            model.addRow(new Object[]{ "—", "No database data",
                "Check DB connection", "—" });
        } else {
            int rank = 1;
            for (GameResult r : top) {
                String date = r.getPlayedAt() != null
                    ? r.getPlayedAt().toLocalDate().toString() : "—";
                model.addRow(new Object[]{ rank++, r.getUsername(), r.getScore(), date });
            }
        }

        return new JScrollPane(buildStyledTable(model, true));
    }

    // ── Вкладка: Файл ────────────────────────────────────────────────────────

    private JScrollPane buildLocalTab() {
        String[] columns = { "#", "Player", "Score", "Duration", "Level", "Date" };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        List<GameResult> results = FileManager.loadResults();

        if (results.isEmpty()) {
            model.addRow(new Object[]{ "—", "No local records yet",
                "—", "—", "—", "—" });
        } else {
            int rank = 1;
            for (GameResult r : results) {
                String dur = String.format("%02d:%02d",
                    r.getDurationSec() / 60, r.getDurationSec() % 60);
                model.addRow(new Object[]{
                    rank++,
                    r.getUsername(),
                    r.getScore(),
                    dur,
                    r.getLevel(),
                    r.getPlayedAt().toLocalDate()
                });
            }
        }

        return new JScrollPane(buildStyledTable(model, false));
    }

    // ── Стилизованная таблица ─────────────────────────────────────────────────

    private JTable buildStyledTable(DefaultTableModel model, boolean highlightTop3) {
        JTable table = new JTable(model);

        // Размеры строк и шрифт
        table.setRowHeight(30);
        table.setFont(new Font("Arial", Font.PLAIN, 15));
        table.setBackground(new Color(0x0F3460));
        table.setForeground(Color.WHITE);
        table.setGridColor(new Color(0x1C3A6A));
        table.setSelectionBackground(new Color(0x2196F3, false));
        table.setSelectionForeground(Color.WHITE);
        table.setFocusable(false);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);

        // Заголовок
        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(0x0A2342));
        header.setForeground(new Color(0xFFD700));
        header.setFont(new Font("Arial", Font.BOLD, 15));
        header.setReorderingAllowed(false);

        // Центрирование ячеек
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focused, int row, int col) {
                Component c = super.getTableCellRendererComponent(
                    t, value, selected, focused, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);

                // Подсветка топ-3 в таблице БД
                if (highlightTop3 && !selected) {
                    switch (row) {
                        case 0 -> c.setBackground(new Color(0x6D5700)); // золото
                        case 1 -> c.setBackground(new Color(0x3A4A5A)); // серебро
                        case 2 -> c.setBackground(new Color(0x5A3A2A)); // бронза
                        default -> c.setBackground(new Color(0x0F3460));
                    }
                } else if (!selected) {
                    c.setBackground(row % 2 == 0
                        ? new Color(0x0F3460)
                        : new Color(0x122D58));
                }
                c.setForeground(Color.WHITE);
                return c;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        return table;
    }

    // ── Утилита кнопок ───────────────────────────────────────────────────────

    private JButton makeBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 16));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(180, 44));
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
