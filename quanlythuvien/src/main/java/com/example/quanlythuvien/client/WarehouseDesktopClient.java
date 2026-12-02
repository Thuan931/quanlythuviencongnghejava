package com.example.quanlythuvien.client;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Ứng dụng Desktop Windows tách biệt (Java Swing) giao tiếp với Server BookNest qua TCP Socket & HttpURLConnection.
 * Dùng cho nhân viên kho và trình diễn xử lý xung đột đa luồng / nhiều client kết nối đồng thời.
 */
public class WarehouseDesktopClient extends JFrame {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTextField hostField = new JTextField("localhost", 12);
    private final JTextField portField = new JTextField("9090", 5);
    private final JTextField httpUrlField = new JTextField("http://localhost:8080", 16);
    private final JTextField emailField = new JTextField("staff@booknest.vn", 16);
    private final JPasswordField passwordField = new JPasswordField("Staff@123", 12);

    private final JLabel statusLabel = new JLabel("Chưa kết nối");
    private final JButton connectBtn = new JButton("Kết nối & Đăng nhập");
    private final JButton disconnectBtn = new JButton("Ngắt kết nối");

    private final DefaultTableModel bookModel = new DefaultTableModel(
            new String[]{"ID", "Mã sách", "Tên sách", "Còn", "Tổng", "Trạng thái"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable bookTable = new JTable(bookModel);
    private final JTextField stockCodeField = new JTextField("SACH0001", 10);
    private final JTextField stockQtyField = new JTextField("10", 5);

    private final DefaultTableModel orderModel = new DefaultTableModel(
            new String[]{"ID", "Mã đơn", "Trạng thái", "Độc giả", "Số cuốn", "Tổng tiền", "Ngày tạo"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable orderTable = new JTable(orderModel);
    private final JComboBox<String> orderFilterBox = new JComboBox<>(
            new String[]{"ALL", "PAID", "CONFIRMED", "PACKING", "SHIPPING", "DELIVERED", "RETURN_REQUESTED", "RETURNING"});
    private final JComboBox<String> targetStatusBox = new JComboBox<>(
            new String[]{"CONFIRMED", "PACKING", "SHIPPING", "DELIVERED", "RETURNING"});
    private final JTextField trackingNoteField = new JTextField("", 14);

    private final JTextField raceCodeField = new JTextField("SACH0001", 10);
    private final JTextField raceStockField = new JTextField("5", 4);
    private final JTextField raceClientsField = new JTextField("12", 4);
    private final JTextArea logArea = new JTextArea();

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private boolean connected = false;

    public WarehouseDesktopClient(String windowTitle) {
        super(windowTitle);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1040, 720);
        setLocationByPlatform(true);
        buildUi();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnectQuietly();
            }
        });
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        root.add(buildConnectionPanel(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Kho sách (Socket + HTTP)", buildBooksTab());
        tabs.addTab("Đơn thuê (Socket)", buildOrdersTab());
        tabs.addTab("Kiểm thử đa luồng & Xung đột", buildConcurrencyTab());

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setBackground(new Color(15, 23, 42));
        logArea.setForeground(new Color(226, 232, 240));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Nhật ký giao tiếp TCP Socket / HttpURLConnection"));
        logScroll.setPreferredSize(new Dimension(1000, 190));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tabs, logScroll);
        split.setResizeWeight(0.68);
        root.add(split, BorderLayout.CENTER);

        setContentPane(root);
        updateConnectionButtons(false);
    }

    private JPanel buildConnectionPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Kết nối Trạm kho BookNest"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.anchor = GridBagConstraints.WEST;

        int c = 0;
        gbc.gridx = c++; gbc.gridy = 0; panel.add(new JLabel("Socket Host:"), gbc);
        gbc.gridx = c++; panel.add(hostField, gbc);
        gbc.gridx = c++; panel.add(new JLabel("Port:"), gbc);
        gbc.gridx = c++; panel.add(portField, gbc);
        gbc.gridx = c++; panel.add(new JLabel("HTTP URL:"), gbc);
        gbc.gridx = c++; panel.add(httpUrlField, gbc);

        c = 0;
        gbc.gridx = c++; gbc.gridy = 1; panel.add(new JLabel("Email NV/Admin:"), gbc);
        gbc.gridx = c++; panel.add(emailField, gbc);
        gbc.gridx = c++; panel.add(new JLabel("Mật khẩu:"), gbc);
        gbc.gridx = c++; panel.add(passwordField, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        connectBtn.addActionListener(e -> connectAndAuth());
        disconnectBtn.addActionListener(e -> disconnect());
        JButton pingBtn = new JButton("PING");
        pingBtn.addActionListener(e -> sendSimpleCommand("PING"));
        btnPanel.add(connectBtn);
        btnPanel.add(disconnectBtn);
        btnPanel.add(pingBtn);
        btnPanel.add(statusLabel);

        gbc.gridx = c; gbc.gridwidth = 2;
        panel.add(btnPanel, gbc);
        return panel;
    }

    private JPanel buildBooksTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton reloadSocketBtn = new JButton("Tải DS sách (TCP Socket)");
        reloadSocketBtn.addActionListener(e -> loadBooksViaSocket());

        JButton checkHttpBtn = new JButton("Kiểm tra Health (HttpURLConnection)");
        checkHttpBtn.addActionListener(e -> checkHttpHealth());

        JButton setStockBtn = new JButton("Cập nhật tồn kho (SET_STOCK)");
        setStockBtn.addActionListener(e -> updateStock());

        toolbar.add(reloadSocketBtn);
        toolbar.add(checkHttpBtn);
        toolbar.add(new JLabel(" | Mã sách:"));
        toolbar.add(stockCodeField);
        toolbar.add(new JLabel("SL còn:"));
        toolbar.add(stockQtyField);
        toolbar.add(setStockBtn);

        bookTable.getSelectionModel().addListSelectionListener(e -> {
            int row = bookTable.getSelectedRow();
            if (row >= 0) {
                stockCodeField.setText(String.valueOf(bookModel.getValueAt(row, 1)));
                stockQtyField.setText(String.valueOf(bookModel.getValueAt(row, 3)));
                raceCodeField.setText(String.valueOf(bookModel.getValueAt(row, 1)));
            }
        });

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(bookTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildOrdersTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton loadBtn = new JButton("Tải đơn thuê (LIST_ORDERS)");
        loadBtn.addActionListener(e -> loadOrders());

        JButton updateBtn = new JButton("Chuyển trạng thái (UPDATE_ORDER)");
        updateBtn.addActionListener(e -> updateSelectedOrder());

        toolbar.add(new JLabel("Lọc:"));
        toolbar.add(orderFilterBox);
        toolbar.add(loadBtn);
        toolbar.add(new JLabel(" | Trạng thái đích:"));
        toolbar.add(targetStatusBox);
        toolbar.add(new JLabel("Mã vận đơn/Ghi chú:"));
        toolbar.add(trackingNoteField);
        toolbar.add(updateBtn);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(orderTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildConcurrencyTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setBorder(BorderFactory.createTitledBorder("Thử nghiệm đồng thời nhiều Socket Client cùng mượn 1 cuốn sách"));

        JButton runRaceBtn = new JButton("Chạy kiểm thử xung đột đa luồng");
        runRaceBtn.addActionListener(e -> runConcurrencyRaceTest());

        JButton spawn3Btn = new JButton("Mở thêm 2 cửa sổ Client nữa (Demo 3 Client)");
        spawn3Btn.addActionListener(e -> {
            SwingUtilities.invokeLater(() -> new WarehouseDesktopClient("BookNest Client #2").setVisible(true));
            SwingUtilities.invokeLater(() -> new WarehouseDesktopClient("BookNest Client #3").setVisible(true));
        });

        top.add(new JLabel("Mã sách:"));
        top.add(raceCodeField);
        top.add(new JLabel("Đặt tồn kho ban đầu:"));
        top.add(raceStockField);
        top.add(new JLabel("Số client/luồng cùng lúc:"));
        top.add(raceClientsField);
        top.add(runRaceBtn);
        top.add(spawn3Btn);

        JTextArea guide = new JTextArea(
                "HƯỚNG DẪN DEMO:\n"
                        + "1. Bấm 'Kết nối & Đăng nhập' ở trên để kết nối tới TCP Socket Server (cổng 9090).\n"
                        + "2. Bấm 'Mở thêm 2 cửa sổ Client nữa' để chứng minh Server phục vụ đồng thời >= 3 Client.\n"
                        + "3. Chọn mã sách (mặc định SACH0001), đặt tồn kho ban đầu = 5 và số client đồng thời = 12,\n"
                        + "   sau đó bấm 'Chạy kiểm thử xung đột đa luồng'.\n"
                        + "4. Hệ thống mở 12 kết nối TCP Socket song song cùng gọi BORROW_ONE|SACH0001.\n"
                        + "   Nhờ khóa bi quan (PESSIMISTIC_WRITE) trong MySQL, đúng 5 luồng mượn thành công,\n"
                        + "   7 luồng bị từ chối 'Hết sách trong kho', tồn kho cuối = 0 (không bao giờ âm!)."
        );
        guide.setEditable(false);
        guide.setBackground(new Color(248, 250, 252));
        guide.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        guide.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(guide), BorderLayout.CENTER);
        return panel;
    }

    private void connectAndAuth() {
        String host = hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Port không hợp lệ.");
            return;
        }
        String email = emailField.getText().trim();
        String pass = new String(passwordField.getPassword());

        runAsync(() -> {
            disconnectQuietly();
            Socket s = new Socket();
            s.connect(new InetSocketAddress(host, port), 4000);
            s.setSoTimeout(15000);
            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter w = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);

            String greeting = r.readLine();
            appendLog("<< " + greeting);
            w.println("AUTH|" + email + "|" + pass);
            String authResp = r.readLine();
            appendLog(">> AUTH|" + email + "|***");
            appendLog("<< " + authResp);
            if (authResp == null || authResp.startsWith("ERR")) {
                s.close();
                throw new IllegalStateException(authResp == null ? "Không nhận được phản hồi" : authResp);
            }
            synchronized (this) {
                this.socket = s;
                this.reader = r;
                this.writer = w;
                this.connected = true;
            }
            SwingUtilities.invokeLater(() -> {
                updateConnectionButtons(true);
                statusLabel.setText("Đã kết nối: " + authResp.replace("OK|", ""));
                statusLabel.setForeground(new Color(15, 118, 110));
                loadBooksViaSocket();
                loadOrders();
            });
        });
    }

    private void disconnect() {
        runAsync(() -> {
            if (connected && writer != null) {
                try {
                    writer.println("QUIT");
                    String bye = reader.readLine();
                    appendLog(">> QUIT | << " + bye);
                } catch (Exception ignored) {
                }
            }
            disconnectQuietly();
            SwingUtilities.invokeLater(() -> {
                updateConnectionButtons(false);
                statusLabel.setText("Đã ngắt kết nối");
                statusLabel.setForeground(Color.DARK_GRAY);
            });
        });
    }

    private synchronized void disconnectQuietly() {
        connected = false;
        try {
            if (reader != null) reader.close();
        } catch (IOException ignored) {
        }
        if (writer != null) {
            writer.close();
        }
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
        reader = null;
        writer = null;
        socket = null;
    }

    private void sendSimpleCommand(String cmd) {
        runAsync(() -> {
            String resp = sendSingleLine(cmd);
            appendLog(">> " + cmd + " | << " + resp);
        });
    }

    private void loadBooksViaSocket() {
        runAsync(() -> {
            List<String> lines = sendMultiLine("LIST_BOOKS");
            SwingUtilities.invokeLater(() -> {
                bookModel.setRowCount(0);
                for (String line : lines) {
                    if (line.startsWith("BOOK|")) {
                        String[] p = line.split("\\|", -1);
                        if (p.length >= 7) {
                            bookModel.addRow(new Object[]{p[1], p[2], p[3], p[4], p[5], p[6]});
                        }
                    }
                }
                appendLog("Đã tải " + bookModel.getRowCount() + " đầu sách qua TCP Socket.");
            });
        });
    }

    private void updateStock() {
        String code = stockCodeField.getText().trim();
        String qty = stockQtyField.getText().trim();
        runAsync(() -> {
            String cmd = "SET_STOCK|" + code + "|" + qty;
            String resp = sendSingleLine(cmd);
            appendLog(">> " + cmd + " | << " + resp);
            if (resp != null && resp.startsWith("OK|")) {
                loadBooksViaSocket();
            }
        });
    }

    private void loadOrders() {
        String filter = String.valueOf(orderFilterBox.getSelectedItem());
        runAsync(() -> {
            String cmd = "ALL".equals(filter) ? "LIST_ORDERS" : "LIST_ORDERS|" + filter;
            List<String> lines = sendMultiLine(cmd);
            SwingUtilities.invokeLater(() -> {
                orderModel.setRowCount(0);
                for (String line : lines) {
                    if (line.startsWith("ORDER|")) {
                        String[] p = line.split("\\|", -1);
                        if (p.length >= 8) {
                            orderModel.addRow(new Object[]{p[1], p[2], p[3], p[4], p[5], p[6], p[7]});
                        }
                    }
                }
                appendLog("Đã tải " + orderModel.getRowCount() + " đơn thuê qua TCP Socket.");
            });
        });
    }

    private void updateSelectedOrder() {
        int row = orderTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một đơn thuê trong bảng.");
            return;
        }
        String orderId = String.valueOf(orderModel.getValueAt(row, 0));
        String target = String.valueOf(targetStatusBox.getSelectedItem());
        String note = trackingNoteField.getText().trim();
        runAsync(() -> {
            String cmd = note.isBlank()
                    ? "UPDATE_ORDER|" + orderId + "|" + target
                    : "UPDATE_ORDER|" + orderId + "|" + target + "|" + note;
            String resp = sendSingleLine(cmd);
            appendLog(">> " + cmd + " | << " + resp);
            loadOrders();
        });
    }

    private void checkHttpHealth() {
        String baseUrl = httpUrlField.getText().trim().replaceAll("/+$", "");
        runAsync(() -> {
            HttpURLConnection conn = (HttpURLConnection) new URL(baseUrl + "/api/public/health").openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            int code = conn.getResponseCode();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(
                    code >= 400 ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    body.append(line);
                }
                appendLog("HTTP GET /api/public/health (" + code + ") -> " + body);
            } finally {
                conn.disconnect();
            }
        });
    }

    private void runConcurrencyRaceTest() {
        String host = hostField.getText().trim();
        int port = Integer.parseInt(portField.getText().trim());
        String email = emailField.getText().trim();
        String pass = new String(passwordField.getPassword());
        String code = raceCodeField.getText().trim();
        int initialStock = Math.max(1, Integer.parseInt(raceStockField.getText().trim()));
        int clients = Math.max(2, Math.min(30, Integer.parseInt(raceClientsField.getText().trim())));

        runAsync(() -> {
            appendLog("=== BẮT ĐẦU TEST XUNG ĐỘT: " + clients + " Socket Client cùng mượn " + code
                    + " (Tồn kho ban đầu = " + initialStock + ") ===");
            String resetResp = sendSingleLine("SET_STOCK|" + code + "|" + initialStock);
            appendLog("Đặt tồn kho ban đầu: " + resetResp);

            ExecutorService pool = Executors.newFixedThreadPool(clients);
            CountDownLatch ready = new CountDownLatch(clients);
            CountDownLatch go = new CountDownLatch(1);
            AtomicInteger okCount = new AtomicInteger();
            AtomicInteger errCount = new AtomicInteger();
            List<String> results = Collections.synchronizedList(new ArrayList<>());

            for (int i = 1; i <= clients; i++) {
                final int idx = i;
                pool.submit(() -> {
                    try (Socket s = new Socket()) {
                        s.connect(new InetSocketAddress(host, port), 5000);
                        s.setSoTimeout(10000);
                        BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                        PrintWriter w = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                        r.readLine();
                        w.println("AUTH|" + email + "|" + pass);
                        r.readLine();
                        ready.countDown();
                        go.await();
                        w.println("BORROW_ONE|" + code);
                        String resp = r.readLine();
                        w.println("QUIT");
                        if (resp != null && resp.startsWith("OK|")) {
                            okCount.incrementAndGet();
                            results.add("Client #" + idx + " -> THÀNH CÔNG: " + resp);
                        } else {
                            errCount.incrementAndGet();
                            results.add("Client #" + idx + " -> TỪ CHỐI: " + resp);
                        }
                    } catch (Exception ex) {
                        ready.countDown();
                        errCount.incrementAndGet();
                        results.add("Client #" + idx + " -> LỖI: " + ex.getMessage());
                    }
                });
            }

            ready.await(8, TimeUnit.SECONDS);
            go.countDown();
            pool.shutdown();
            pool.awaitTermination(20, TimeUnit.SECONDS);

            for (String line : results) {
                appendLog(line);
            }
            String afterStock = sendSingleLine("STOCK|" + code);
            appendLog("=== KẾT QUẢ: Thành công = " + okCount.get() + ", Từ chối = " + errCount.get()
                    + " | Trạng thái kho sau test: " + afterStock + " ===");
            loadBooksViaSocket();
        });
    }

    private synchronized String sendSingleLine(String cmd) throws IOException {
        ensureConnected();
        writer.println(cmd);
        String line = reader.readLine();
        if (line == null) {
            throw new IOException("Server đã đóng kết nối.");
        }
        return line;
    }

    private synchronized List<String> sendMultiLine(String cmd) throws IOException {
        ensureConnected();
        writer.println(cmd);
        List<String> lines = new ArrayList<>();
        String line;
        while ((line = reader.readLine()) != null) {
            if ("END".equals(line)) {
                break;
            }
            if (!line.isBlank()) {
                lines.add(line);
            }
        }
        return lines;
    }

    private void ensureConnected() throws IOException {
        if (!connected || writer == null || reader == null) {
            throw new IOException("Vui lòng kết nối tới TCP Socket Server trước.");
        }
    }

    private void updateConnectionButtons(boolean isConnected) {
        connectBtn.setEnabled(!isConnected);
        disconnectBtn.setEnabled(isConnected);
    }

    private void appendLog(String message) {
        String line = "[" + LocalTime.now().format(TIME_FMT) + "] " + message + "\n";
        SwingUtilities.invokeLater(() -> {
            logArea.append(line);
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void runAsync(ThrowingRunnable task) {
        new Thread(() -> {
            try {
                task.run();
            } catch (Exception ex) {
                appendLog("LỖI: " + ex.getMessage());
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Thông báo", JOptionPane.WARNING_MESSAGE));
            }
        }, "swing-worker").start();
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        int count = 1;
        if (args != null && args.length > 0) {
            try {
                count = Math.max(1, Math.min(5, Integer.parseInt(args[0])));
            } catch (NumberFormatException ignored) {
            }
        }
        final int total = count;
        SwingUtilities.invokeLater(() -> {
            for (int i = 1; i <= total; i++) {
                WarehouseDesktopClient client = new WarehouseDesktopClient(
                        "BookNest Desktop Client #" + i + " (TCP Socket + HTTP)");
                client.setLocation(60 + (i - 1) * 40, 40 + (i - 1) * 35);
                client.setVisible(true);
            }
        });
    }
}
