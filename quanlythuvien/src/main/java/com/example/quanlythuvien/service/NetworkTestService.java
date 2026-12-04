package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.NetworkTestResult;
import com.example.quanlythuvien.entity.NetworkLog;
import com.example.quanlythuvien.repository.NetworkLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class NetworkTestService {

    private final NetworkLogRepository networkLogRepository;

    @Value("${app.socket.host:localhost}")
    private String host;

    @Value("${app.socket.port:9090}")
    private int port;

    public NetworkTestResult testClients(int clientCount) {
        int total = Math.max(1, Math.min(20, clientCount));
        List<String> logs = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();
        long start = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(total);
        CountDownLatch startGate = new CountDownLatch(1);
        for (int i = 1; i <= total; i++) {
            final int clientNo = i;
            executor.submit(() -> {
                try {
                    startGate.await();
                    String result = runClient(clientNo);
                    success.incrementAndGet();
                    logs.add("Client " + clientNo + " → " + result);
                    saveLog(clientNo, result, true);
                } catch (Exception ex) {
                    failure.incrementAndGet();
                    String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                    logs.add("Client " + clientNo + " → Lỗi: " + message);
                    saveLog(clientNo, "Lỗi: " + message, false);
                }
            });
        }
        startGate.countDown();
        executor.shutdown();
        try {
            if (!executor.awaitTermination(20, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
        return new NetworkTestResult(total, success.get(), failure.get(),
                System.currentTimeMillis() - start, logs);
    }

    private String runClient(int clientNo) throws Exception {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 3000);
            socket.setSoTimeout(5000);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter writer = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            String greeting = reader.readLine();
            if (greeting == null || !greeting.startsWith("BOOKNEST")) {
                throw new IllegalStateException("Không nhận được lời chào từ server");
            }
            writer.println("PING");
            String pong = reader.readLine();
            if (!"PONG".equals(pong)) {
                throw new IllegalStateException("Phản hồi PING không hợp lệ: " + pong);
            }
            writer.println("LIST_BOOKS");
            int bookLines = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                if ("END".equals(line)) {
                    break;
                }
                if (line.startsWith("BOOK|")) {
                    bookLines++;
                }
            }
            writer.println("QUIT");
            return "PING OK, nhận " + bookLines + " đầu sách từ TCP server";
        }
    }

    private void saveLog(int clientNo, String result, boolean success) {
        try {
            NetworkLog log = new NetworkLog();
            log.setDiaChiIp(host + ":" + port);
            log.setCongCu("Web - kiểm thử " + clientNo + " client");
            log.setLenh("PING; LIST_BOOKS; QUIT");
            log.setKetQua(result.length() > 1000 ? result.substring(0, 1000) : result);
            log.setThanhCong(success);
            log.setThoiGianXuLy(0);
            log.setNguoiDung("Quản trị viên");
            networkLogRepository.save(log);
        } catch (Exception ex) {
            log.debug("Không lưu được nhật ký mạng: {}", ex.getMessage());
        }
    }
}
