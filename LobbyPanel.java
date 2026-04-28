package com.carracing.view;

import com.carracing.network.*;
import com.carracing.utils.Constants;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * LobbyPanel — экран браузера комнат.
 *
 * Показывает список активных комнат из LobbyServer.
 * Позволяет:
 *   - Обновить список
 *   - Войти в выбранную комнату (с паролем если нужно)
 *   - Создать свою комнату
 *   - Вернуться в меню
 */
public class LobbyPanel extends JPanel {

    private final MainFrame    mainFrame;
    private final String       playerName;
    private final LobbyClient  lobbyClient;

    private DefaultTableModel  tableModel;
    private JTable             roomTable;
    private JLabel             statusLabel;
    private JButton            joinBtn;
    private List<LobbyRoom>    currentRooms;

    // Цвета
    private static final Color BG       = new Color(0x1A1A2E);
    private static final Color BG_DARK  = new Color(0x0F3460);
    private static final Color GOLD     = new Color(0xFFD700);
    private static final Color GREEN    = new Color(0x4CAF50);
    private static final Color BLUE     = new Color(0x2196F3);
    private static final Color ORANGE   = new Color(0xFF9800);
    private static final Color RED      = new Color(0xF44336);

    public LobbyPanel(MainFrame mainFrame, String playerName, LobbyClient lobbyClient) {
        this.mainFrame   = mainFrame;
        this.playerName  = playerName;
        this.lobbyClient = lobbyClient;

        setLayout(new BorderLayout(10, 10));
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        buildUI();
        refreshRooms(); // загрузить список при открытии
    }

    private void buildUI() {
        // ── Заголовок ─────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_DARK);
        header.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel("\uD83C\uDF10  GAME LOBBY", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 32));
        title.setForeground(GOLD);
        header.add(title, BorderLayout.CENTER);

        JLabel player = new JLabel("Playing as: " + playerName, SwingConstants.RIGHT);
        player.setForeground(new Color(0xAAAAAA));
        player.setFont(new Font("Arial", Font.ITALIC, 13));
        header.add(player, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // ── Таблица комнат ────────────────────────────────────────────────────
        String[] cols = { "Room Name", "Host", "Players", "Password", "Status" };
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        roomTable = new JTable(tableModel);
        styleTable();

        // Двойной клик = войти
        roomTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) onJoinSelected();
            }
        });
        // Одиночный клик = активировать кнопку Join
        roomTable.getSelectionModel().addListSelectionListener(e -> {
            joinBtn.setEnabled(roomTable.getSelectedRow() >= 0);
        });

        JScrollPane scroll = new JScrollPane(roomTable);
        scroll.setBackground(BG_DARK);
        scroll.getViewport().setBackground(BG_DARK);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0x2196F3), 1));
        add(scroll, BorderLayout.CENTER);

        // ── Нижняя панель ─────────────────────────────────────────────────────
        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.setBackground(BG);
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        // Статус
        statusLabel = new JLabel("Connecting to lobby server...", SwingConstants.LEFT);
        statusLabel.setForeground(new Color(0x888888));
        statusLabel.setFont(new Font("Arial", Font.ITALIC, 13));
        bottom.add(statusLabel, BorderLayout.WEST);

        // Кнопки справа
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setBackground(BG);

        JButton refreshBtn = makeBtn("\u21BA  Refresh",     BLUE);
        joinBtn            = makeBtn("\u25B6  Join Room",   GREEN);
        JButton createBtn  = makeBtn("\u271A  Create Room", ORANGE);
        JButton backBtn    = makeBtn("\u2190  Back",        new Color(0x607D8B));

        joinBtn.setEnabled(false);

        refreshBtn.addActionListener(e -> refreshRooms());
        joinBtn.addActionListener(e   -> onJoinSelected());
        createBtn.addActionListener(e -> onCreateRoom());
        backBtn.addActionListener(e   -> mainFrame.showMenu());

        btnPanel.add(backBtn);
        btnPanel.add(refreshBtn);
        btnPanel.add(createBtn);
        btnPanel.add(joinBtn);
        bottom.add(btnPanel, BorderLayout.EAST);

        add(bottom, BorderLayout.SOUTH);
    }

    // ── Обновление списка ─────────────────────────────────────────────────────

    public void refreshRooms() {
        setStatus("Refreshing...", new Color(0xAAAAAA));
        joinBtn.setEnabled(false);

        new Thread(() -> {
            boolean alive = lobbyClient.ping();
            if (!alive) {
                SwingUtilities.invokeLater(() ->
                        setStatus("❌ Cannot reach lobby server at "
                                        + lobbyClient.getLobbyHost() + ":" + lobbyClient.getLobbyPort(),
                                RED));
                return;
            }
            List<LobbyRoom> rooms = lobbyClient.getRooms();
            SwingUtilities.invokeLater(() -> populateTable(rooms));
        }, "lobby-refresh").start();
    }

    private void populateTable(List<LobbyRoom> rooms) {
        this.currentRooms = rooms;
        tableModel.setRowCount(0);

        if (rooms.isEmpty()) {
            setStatus("No rooms available. Create one!", new Color(0xFFD700));
            return;
        }

        for (LobbyRoom r : rooms) {
            String pw     = r.hasPassword() ? "\uD83D\uDD12 Yes" : "\uD83D\uDD13 No";
            String status = r.isFull() ? "FULL" : "Open";
            tableModel.addRow(new Object[]{
                    r.getRoomName(),
                    r.getHostName(),
                    r.getPlayerCount() + " / " + r.getMaxPlayers(),
                    pw,
                    status
            });
        }
        setStatus("Found " + rooms.size() + " room(s). Double-click or select + Join.", GREEN);
    }

    // ── Войти в комнату ───────────────────────────────────────────────────────

    private void onJoinSelected() {
        int row = roomTable.getSelectedRow();
        if (row < 0 || currentRooms == null || row >= currentRooms.size()) return;

        LobbyRoom room = currentRooms.get(row);

        if (room.isFull()) {
            JOptionPane.showMessageDialog(this, "This room is full!", "Full", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Запросить пароль если нужен
        String password = "";
        if (room.hasPassword()) {
            JPasswordField pwField = new JPasswordField(16);
            pwField.setBackground(new Color(0x16213E));
            pwField.setForeground(Color.WHITE);
            pwField.setCaretColor(Color.WHITE);

            JPanel p = new JPanel(new BorderLayout(5, 5));
            p.setBackground(BG);
            JLabel lbl = new JLabel("Room \"" + room.getRoomName() + "\" requires a password:");
            lbl.setForeground(Color.WHITE);
            p.add(lbl, BorderLayout.NORTH);
            p.add(pwField, BorderLayout.CENTER);

            int res = JOptionPane.showConfirmDialog(this, p, "\uD83D\uDD12 Enter Password",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (res != JOptionPane.OK_OPTION) return;
            password = new String(pwField.getPassword()).trim();
        }

        final String finalPassword = password;
        setStatus("Joining room \"" + room.getRoomName() + "\"...", BLUE);

        // Уведомить лобби-сервер
        String hostData = lobbyClient.joinRoom(room.getId());
        if (hostData == null) {
            setStatus("Failed to join room.", RED);
            JOptionPane.showMessageDialog(this, "Could not join this room.\nIt may have closed.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Разобрать ip:port
        String[] parts = hostData.split(":");
        if (parts.length < 2) {
            setStatus("Bad server address from lobby.", RED);
            return;
        }
        String hostIp   = parts[0];
        int    gamePort;
        try { gamePort = Integer.parseInt(parts[1]); }
        catch (NumberFormatException e) { setStatus("Bad port.", RED); return; }

        // Подключиться к GameServer
        connectToGameServer(hostIp, gamePort, finalPassword, room.getRoomName());
    }

    // В LobbyPanel.java, заменить метод connectToGameServer:

    private void connectToGameServer(String ip, int port, String password, String roomName) {
        new Thread(() -> {
            GameClient client = new GameClient(ip, port);
            boolean ok = client.connect();

            final String finalPassword = password;

            SwingUtilities.invokeLater(() -> {
                if (!ok) {
                    setStatus("Cannot connect to game server at " + ip + ":" + port, RED);
                    JOptionPane.showMessageDialog(this,
                            "Cannot connect to game server.\nHost may have closed the room.",
                            "Connection Failed", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // ВСЕГДА показываем WaitingRoom для клиента
                mainFrame.showClientWaitingRoom(playerName, roomName,
                        !finalPassword.isEmpty(), client);
            });
        }, "join-thread").start();
    }
    // ── Создать комнату ───────────────────────────────────────────────────────

    private void onCreateRoom() {
        // Диалог создания комнаты
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 8));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Название комнаты
        JLabel nameL = label("Room Name:");
        JTextField nameF = field(playerName + "'s Room");

        // Пароль (опционально)
        JLabel pwL = label("Password (leave empty for no password):");
        JPasswordField pwF = new JPasswordField();
        pwF.setBackground(new Color(0x16213E));
        pwF.setForeground(Color.WHITE);
        pwF.setCaretColor(Color.WHITE);

        // Порт сервера
        JLabel portL = label("Game Port (default " + Constants.SERVER_PORT + "):");
        JTextField portF = field(String.valueOf(Constants.SERVER_PORT));

        panel.add(nameL); panel.add(nameF);
        panel.add(pwL);   panel.add(pwF);
        panel.add(portL); panel.add(portF);

        int res = JOptionPane.showConfirmDialog(this, panel,
                "\u271A Create Room", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String roomName = nameF.getText().trim();
        if (roomName.isEmpty()) roomName = playerName + "'s Room";
        String pw       = new String(pwF.getPassword()).trim();
        int    gamePort;
        try { gamePort = Integer.parseInt(portF.getText().trim()); }
        catch (NumberFormatException e) { gamePort = Constants.SERVER_PORT; }

        final String finalRoomName = roomName;
        final String finalPw       = pw;
        final int    finalPort     = gamePort;

        setStatus("Starting game server on port " + finalPort + "...", BLUE);
        mainFrame.createAndHostRoom(playerName, finalRoomName, finalPw, finalPort, lobbyClient);
    }

    // ── Утилиты UI ────────────────────────────────────────────────────────────

    private void styleTable() {
        roomTable.setRowHeight(32);
        roomTable.setFont(new Font("Arial", Font.PLAIN, 14));
        roomTable.setBackground(BG_DARK);
        roomTable.setForeground(Color.WHITE);
        roomTable.setGridColor(new Color(0x1C3A6A));
        roomTable.setSelectionBackground(new Color(0x2196F3));
        roomTable.setSelectionForeground(Color.WHITE);
        roomTable.setFocusable(false);
        roomTable.setShowVerticalLines(false);

        JTableHeader header = roomTable.getTableHeader();
        header.setBackground(new Color(0x0A2342));
        header.setForeground(GOLD);
        header.setFont(new Font("Arial", Font.BOLD, 14));
        header.setReorderingAllowed(false);

        // Рендерер: подсветка полных комнат и статуса пароля
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected, boolean focused, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, focused, row, col);
                setHorizontalAlignment(CENTER);
                if (!selected) {
                    setBackground(row % 2 == 0 ? BG_DARK : new Color(0x122D58));
                    setForeground(Color.WHITE);
                    // Колонка Status
                    if (col == 4) {
                        String v = value != null ? value.toString() : "";
                        setForeground(v.equals("FULL") ? RED : GREEN);
                        setFont(getFont().deriveFont(Font.BOLD));
                    }
                }
                return this;
            }
        };
        for (int i = 0; i < roomTable.getColumnCount(); i++)
            roomTable.getColumnModel().getColumn(i).setCellRenderer(renderer);

        // Ширины колонок
        int[] widths = {200, 130, 80, 90, 80};
        for (int i = 0; i < widths.length; i++)
            roomTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
    }

    private void setStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setForeground(color);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xCCCCCC));
        l.setFont(new Font("Arial", Font.PLAIN, 14));
        return l;
    }

    private JTextField field(String value) {
        JTextField f = new JTextField(value);
        f.setBackground(new Color(0x16213E));
        f.setForeground(Color.WHITE);
        f.setCaretColor(Color.WHITE);
        f.setBorder(BorderFactory.createLineBorder(BLUE));
        return f;
    }

    private JButton makeBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 14));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(145, 40));
        btn.setOpaque(true);
        Color hover = bg.darker();
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(hover); }
            @Override public void mouseExited (MouseEvent e) { btn.setBackground(bg); }
        });
        return btn;
    }
}
