package com.example.quanlythuvien.service;

import com.example.quanlythuvien.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AsyncNotificationPusher {

    private final NotificationWebSocketHandler webSocketHandler;
    private final TaskLogService taskLogService;

    @Async("taskExecutor")
    public void push(String email, String title, String message, String link, String type) {
        long start = System.currentTimeMillis();
        try {
            webSocketHandler.sendToUser(email, title, message, link, type);
            taskLogService.log("Đẩy thông báo WebSocket", "Gửi tới " + email + " trên luồng "
                    + Thread.currentThread().getName(), System.currentTimeMillis() - start, true);
        } catch (Exception ex) {
            log.warn("Không đẩy được thông báo: {}", ex.getMessage());
            taskLogService.log("Đẩy thông báo WebSocket", "Lỗi: " + ex.getMessage(),
                    System.currentTimeMillis() - start, false);
        }
    }

    @Async("taskExecutor")
    public void pushToStaff(String title, String message, String link, String type) {
        long start = System.currentTimeMillis();
        try {
            webSocketHandler.sendToStaff(title, message, link, type);
            taskLogService.log("Đẩy thông báo cho nhân viên", "Luồng " + Thread.currentThread().getName(),
                    System.currentTimeMillis() - start, true);
        } catch (Exception ex) {
            taskLogService.log("Đẩy thông báo cho nhân viên", "Lỗi: " + ex.getMessage(),
                    System.currentTimeMillis() - start, false);
        }
    }
}
