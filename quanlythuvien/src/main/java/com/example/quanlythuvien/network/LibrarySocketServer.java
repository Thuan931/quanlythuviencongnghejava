package com.example.quanlythuvien.network;

import com.example.quanlythuvien.entity.NetworkLog;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.repository.NetworkLogRepository;
import com.example.quanlythuvien.service.BookService;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.UserService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
@RequiredArgsConstructor
@Slf4j
public class LibrarySocketServer {

    private final UserService userService;
    private final BookService bookService;
    private final OrderService orderService;
    private final NetworkLogRepository networkLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.socket.port:9090}")
    private int port;

    @Value("${app.socket.enabled:true}")
    private boolean enabled;

    private ServerSocket serverSocket;
    private ExecutorService pool;
    private volatile boolean running;

    @PostConstruct
    public void start() {
        if (!enabled) {
            log.info("TCP Socket server đang tắt (app.socket.enabled=false).");
            return;
        }
        try {
            serverSocket = new ServerSocket(port);
            running = true;
            pool = Executors.newCachedThreadPool(runnable -> {
                Thread thread = new Thread(runnable, "booknest-socket-client");
                thread.setDaemon(true);
                return thread;
            });
            Thread acceptThread = new Thread(this::acceptLoop, "booknest-socket-server");
            acceptThread.setDaemon(true);
            acceptThread.start();
            log.info("TCP Socket server BookNest đang chạy tại cổng {}", port);
        } catch (IOException ex) {
            log.warn("Không khởi động được TCP Socket server tại cổng {}: {}", port, ex.getMessage());
        }
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                pool.submit(() -> handle(socket));
            } catch (IOException ex) {
                if (running) {
                    log.warn("Lỗi chấp nhận kết nối socket: {}", ex.getMessage());
                }
            }
        }
    }

    private void handle(Socket socket) {
        String ip = socket.getInetAddress().getHostAddress();
        User[] sessionUser = {null};
        try (socket;
             BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            socket.setSoTimeout(180_000);
            writer.println("BOOKNEST|1.0|Chào mừng tới trạm kho BookNest. Gõ HELP để xem lệnh.");
            String line;
            while ((line = reader.readLine()) != null) {
                String command = line.trim();
                if (command.isEmpty()) {
                    continue;
                }
                long start = System.currentTimeMillis();
                boolean[] success = {true};
                String result;
                try {
                    result = execute(command, sessionUser[0], current -> sessionUser[0] = current);
                    if (result.startsWith("ERR")) {
                        success[0] = false;
                    }
                } catch (Exception ex) {
                    success[0] = false;
                    result = "ERR|" + ex.getMessage();
                }
                writer.println(result);
                saveLog(ip, command, result, success[0], System.currentTimeMillis() - start, sessionUser[0]);
                if (command.equalsIgnoreCase("QUIT")) {
                    break;
                }
            }
        } catch (Exception ex) {
            log.debug("Socket client {} kết thúc: {}", ip, ex.getMessage());
        }
    }

    private String execute(String command, User user, java.util.function.Consumer<User> setUser) {
        String[] parts = command.split("\\|");
        String action = parts[0].toUpperCase(Locale.ROOT);
        switch (action) {
            case "HELP":
                return "OK|HELP|AUTH|email|matkhau; WHOAMI; LIST_BOOKS; STOCK|maSach; SET_STOCK|maSach|soLuong; "
                        + "BORROW_ONE|maSach; LIST_ORDERS|TRANG_THAI; UPDATE_ORDER|id|TRANG_THAI; PING; QUIT";
            case "PING":
                return "PONG";
            case "AUTH": {
                if (parts.length < 3) {
                    return "ERR|Cú pháp: AUTH|email|matkhau";
                }
                Optional<User> found = userService.findByEmail(parts[1]);
                if (found.isEmpty() || !passwordEncoder.matches(parts[2], found.get().getMatKhau())) {
                    return "ERR|Sai email hoặc mật khẩu";
                }
                setUser.accept(found.get());
                return "OK|" + found.get().getHoTen() + "|" + found.get().getVaiTro().name();
            }
            case "WHOAMI":
                return user == null ? "ERR|Chưa đăng nhập" : "OK|" + user.getHoTen() + "|" + user.getVaiTro().name();
            case "LIST_BOOKS": {
                List<String> lines = bookService.socketBooks();
                return lines.isEmpty() ? "END" : String.join("\n", lines) + "\nEND";
            }
            case "STOCK": {
                if (parts.length < 2) {
                    return "ERR|Cú pháp: STOCK|maSach";
                }
                var book = bookService.getByMaSach(parts[1]);
                return "STOCK|" + book.getMaSach() + "|" + book.getTenSach() + "|"
                        + book.getSoLuongCon() + "|" + book.getSoLuongTong();
            }
            case "SET_STOCK": {
                if (!isStaff(user)) {
                    return "ERR|Cần đăng nhập bằng tài khoản nhân viên/quản trị";
                }
                if (parts.length < 3) {
                    return "ERR|Cú pháp: SET_STOCK|maSach|soLuong";
                }
                int quantity;
                try {
                    quantity = Integer.parseInt(parts[2].trim());
                } catch (NumberFormatException ex) {
                    return "ERR|Số lượng không hợp lệ";
                }
                return bookService.socketSetStock(parts[1], quantity);
            }
            case "BORROW_ONE": {
                if (!isStaff(user)) {
                    return "ERR|Cần đăng nhập bằng tài khoản nhân viên/quản trị";
                }
                if (parts.length < 2) {
                    return "ERR|Cú pháp: BORROW_ONE|maSach";
                }
                return bookService.socketBorrowOne(parts[1]);
            }
            case "LIST_ORDERS": {
                if (!isStaff(user)) {
                    return "ERR|Cần đăng nhập bằng tài khoản nhân viên/quản trị";
                }
                OrderStatus status = null;
                if (parts.length > 1 && !parts[1].isBlank() && !"ALL".equalsIgnoreCase(parts[1])) {
                    try {
                        status = OrderStatus.valueOf(parts[1].toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException ex) {
                        return "ERR|Trạng thái không hợp lệ";
                    }
                }
                List<String> orderLines = orderService.socketOrders(status);
                return orderLines.isEmpty() ? "END" : String.join("\n", orderLines) + "\nEND";
            }
            case "UPDATE_ORDER": {
                if (!isStaff(user)) {
                    return "ERR|Cần đăng nhập bằng tài khoản nhân viên/quản trị";
                }
                if (parts.length < 3) {
                    return "ERR|Cú pháp: UPDATE_ORDER|id|TRANG_THAI";
                }
                long id;
                try {
                    id = Long.parseLong(parts[1].trim());
                } catch (NumberFormatException ex) {
                    return "ERR|Mã đơn không hợp lệ";
                }
                OrderStatus target;
                try {
                    target = OrderStatus.valueOf(parts[2].toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    return "ERR|Trạng thái không hợp lệ";
                }
                String note = parts.length > 3 ? parts[3] : null;
                var order = orderService.updateStatusFromSocket(id, target, user, note);
                return "OK|" + order.getMaDon() + "|" + order.getTrangThai().name();
            }
            case "QUIT":
                return "BYE|Tạm biệt";
            default:
                return "ERR|Lệnh không hỗ trợ: " + action;
        }
    }

    private boolean isStaff(User user) {
        return user != null && (user.getVaiTro() == Role.ADMIN || user.getVaiTro() == Role.STAFF);
    }

    private void saveLog(String ip, String command, String result, boolean success, long elapsed, User user) {
        try {
            NetworkLog log = new NetworkLog();
            log.setDiaChiIp(ip);
            log.setCongCu("TCP Socket Client");
            log.setLenh(command.length() > 500 ? command.substring(0, 500) : command);
            log.setKetQua(result.length() > 1000 ? result.substring(0, 1000) : result);
            log.setThanhCong(success);
            log.setThoiGianXuLy(elapsed);
            log.setNguoiDung(user == null ? "Khách" : user.getHoTen());
            networkLogRepository.save(log);
        } catch (Exception ex) {
            log.debug("Không ghi được nhật ký mạng: {}", ex.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        if (pool != null) {
            pool.shutdownNow();
        }
        log.info("Đã dừng TCP Socket server.");
    }

    public int getPort() {
        return port;
    }

    public boolean isRunning() {
        return running;
    }
}
