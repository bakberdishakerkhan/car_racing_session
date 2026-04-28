package com.carracing.view;

import com.carracing.controller.GameController;
import com.carracing.network.*;
import com.carracing.utils.Constants;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * MainMenuPanel — главное меню с кнопкой Multiplayer Lobby.
 */
public class MainMenuPanel extends JPanel {

    private final GameController controller;
    private final MainFrame      mainFrame;
    private       JTextField     nameField;

    public MainMenuPanel(GameController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame  = mainFrame;
        setLayout(new GridBagLayout());
        setBackground(new Color(0x1A1A2E));
        buildUI();
    }

    private void buildUI() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets  = new Insets(8, 0, 8, 0);
        gbc.gridx   = 0;
        gbc.fill    = GridBagConstraints.HORIZONTAL;
        gbc.anchor  = GridBagConstraints.CENTER;

        // Логотип
        JLabel emoji = new JLabel("\uD83C\uDFCE\uFE0F", SwingConstants.CENTER);
        emoji.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 55));
        gbc.gridy = 0; add(emoji, gbc);

        JLabel title = new JLabel("CAR RACING", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 46));
        title.setForeground(new Color(0xFFD700));
        gbc.gridy = 1; add(title, gbc);

        JLabel sub = new JLabel("GAME", SwingConstants.CENTER);
        sub.setFont(new Font("Arial", Font.BOLD, 24));
        sub.setForeground(new Color(0xF44336));
        gbc.gridy = 2; add(sub, gbc);

        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(0x444466));
        sep.setPreferredSize(new Dimension(300, 2));
        gbc.gridy = 3; add(sep, gbc);

        // Имя
        JLabel nameLabel = new JLabel("Your Name:", SwingConstants.CENTER);
        nameLabel.setForeground(new Color(0xCCCCCC));
        nameLabel.setFont(new Font("Arial", Font.PLAIN, 15));
        gbc.gridy = 4; add(nameLabel, gbc);

        nameField = new JTextField("Player1", 18);
        nameField.setFont(new Font("Arial", Font.PLAIN, 18));
        nameField.setHorizontalAlignment(JTextField.CENTER);
        nameField.setBackground(new Color(0x16213E));
        nameField.setForeground(Color.WHITE);
        nameField.setCaretColor(Color.WHITE);
        nameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x2196F3), 2),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        nameField.addActionListener(e -> onSingle());
        gbc.gridy = 5; add(nameField, gbc);

        // ── Кнопки ────────────────────────────────────────────────────────────

        JButton singleBtn = makeBtn("\u25B6  Single Player",      new Color(0x4CAF50));
        singleBtn.addActionListener(e -> onSingle());
        gbc.gridy = 6; add(singleBtn, gbc);

        JButton lobbyBtn  = makeBtn("\uD83C\uDF10  Multiplayer Lobby", new Color(0x9C27B0));
        lobbyBtn.addActionListener(e -> onOpenLobby());
        gbc.gridy = 7; add(lobbyBtn, gbc);

        JButton lbBtn     = makeBtn("\uD83C\uDFC6  Leaderboard",   new Color(0x2196F3));
        lbBtn.addActionListener(e -> mainFrame.showLeaderboard());
        gbc.gridy = 8; add(lbBtn, gbc);

        JButton exitBtn   = makeBtn("\u2715  Exit",                new Color(0xF44336));
        exitBtn.addActionListener(e -> System.exit(0));
        gbc.gridy = 9; add(exitBtn, gbc);

        JLabel hint = new JLabel("WASD / Arrows  |  P = Pause  |  M = Mute",
                SwingConstants.CENTER);
        hint.setForeground(new Color(0x555577));
        hint.setFont(new Font("Arial", Font.ITALIC, 12));
        gbc.gridy = 10; add(hint, gbc);
    }

    private void onSingle() {
        mainFrame.showGame(getPlayerName());
    }

    /**
     * Открыть лобби.
     * Спрашиваем IP лобби-сервера, затем проверяем доступность.
     * Если лобби не запущено — предлагаем запустить его здесь.
     */
    private void onOpenLobby() {
        String name = getPlayerName();

        // Диалог: где лобби-сервер?
        JPanel p = new JPanel(new GridLayout(0, 1, 5, 6));
        p.setBackground(new Color(0x1A1A2E));

        JLabel l = new JLabel("Lobby Server IP  (same PC = localhost):");
        l.setForeground(Color.WHITE);
        JTextField ipF = new JTextField(Constants.SERVER_HOST, 18);
        ipF.setBackground(new Color(0x16213E));
        ipF.setForeground(Color.WHITE);
        ipF.setCaretColor(Color.WHITE);

        JCheckBox startLocalCb = new JCheckBox("Start lobby server on this PC");
        startLocalCb.setBackground(new Color(0x1A1A2E));
        startLocalCb.setForeground(new Color(0xCCCCCC));
        startLocalCb.setFont(new Font("Arial", Font.PLAIN, 13));

        p.add(l); p.add(ipF); p.add(startLocalCb);

        int res = JOptionPane.showConfirmDialog(this, p, "Multiplayer Lobby",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String ip = ipF.getText().trim();
        if (ip.isEmpty()) ip = Constants.SERVER_HOST;
        boolean startLocal = startLocalCb.isSelected();

        final String finalIp = ip;

        if (startLocal) {
            startLobbyServerLocally();
            try { Thread.sleep(600); } catch (InterruptedException ignored) {}
        }

        LobbyClient lobbyClient = new LobbyClient(finalIp, LobbyServer.LOBBY_PORT);
        mainFrame.showLobby(name, lobbyClient);
    }

    /** Запустить LobbyServer в daemon-потоке. */
    private void startLobbyServerLocally() {
        Thread t = new Thread(() -> {
            new LobbyServer(LobbyServer.LOBBY_PORT).start();
        }, "lobby-server-thread");
        t.setDaemon(true);
        t.start();
        System.out.println("[Menu] Local LobbyServer started on port " + LobbyServer.LOBBY_PORT);
    }

    private String getPlayerName() {
        String n = nameField.getText().trim();
        return n.isEmpty() ? "Player1" : n;
    }

    private JButton makeBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 17));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(290, 48));
        btn.setOpaque(true);
        Color hover = bg.darker();
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(hover); }
            @Override public void mouseExited (MouseEvent e) { btn.setBackground(bg); }
        });
        return btn;
    }
}
