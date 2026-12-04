package com.example.quanlythuvien.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class NotificationWebSocketHandler extends TextWebSocketHandler {

    private final ConcurrentHashMap<String, Set<WebSocketSession>> sessionsByEmail = new ConcurrentHashMap<>();
    private final Set<WebSocketSession> staffSessions = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String email = getEmail(session);
        if (email == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Chưa đăng nhập"));
            return;
        }
        sessionsByEmail.computeIfAbsent(email, key -> ConcurrentHashMap.newKeySet()).add(session);
        if (isStaff(session)) {
            staffSessions.add(session);
        }
        send(session, "{\"type\":\"CONNECTED\",\"message\":\"Đã kết nối thông báo trực tuyến\"}");
        log.info("WebSocket connected: {} ({} kết nối)", email, sessionsByEmail.get(email).size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        if ("PING".equalsIgnoreCase(payload)) {
            send(session, "PONG");
        } else if ("WHOAMI".equalsIgnoreCase(payload)) {
            send(session, "{\"type\":\"WHOAMI\",\"email\":\"" + json(getEmail(session)) + "\"}");
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String email = getEmail(session);
        if (email != null) {
            Set<WebSocketSession> sessions = sessionsByEmail.get(email);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    sessionsByEmail.remove(email);
                }
            }
        }
        staffSessions.remove(session);
        log.info("WebSocket closed: {} - {}", email, status);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("WebSocket transport error: {}", exception.getMessage());
        try {
            session.close(CloseStatus.SERVER_ERROR);
        } catch (IOException ignored) {
        }
    }

    public void sendToUser(String email, String title, String message, String link, String type) {
        if (email == null) {
            return;
        }
        Set<WebSocketSession> sessions = sessionsByEmail.get(email);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String json = "{\"type\":\"NOTIFICATION\",\"loai\":\"" + json(type) + "\",\"title\":\"" + json(title)
                + "\",\"message\":\"" + json(message) + "\",\"link\":\"" + json(link == null ? "" : link) + "\"}";
        for (WebSocketSession session : sessions) {
            send(session, json);
        }
    }

    public void sendToStaff(String title, String message, String link, String type) {
        String json = "{\"type\":\"NOTIFICATION\",\"loai\":\"" + json(type) + "\",\"title\":\"" + json(title)
                + "\",\"message\":\"" + json(message) + "\",\"link\":\"" + json(link == null ? "" : link) + "\"}";
        for (WebSocketSession session : staffSessions) {
            send(session, json);
        }
    }

    public int getActiveSessionCount() {
        return sessionsByEmail.values().stream().mapToInt(Set::size).sum();
    }

    public int getActiveUserCount() {
        return sessionsByEmail.size();
    }

    public int getStaffSessionCount() {
        return staffSessions.size();
    }

    private void send(WebSocketSession session, String payload) {
        if (!session.isOpen()) {
            return;
        }
        try {
            synchronized (session) {
                session.sendMessage(new TextMessage(payload));
            }
        } catch (IOException ex) {
            log.debug("Không gửi được WebSocket: {}", ex.getMessage());
        }
    }

    private String getEmail(WebSocketSession session) {
        return session.getPrincipal() == null ? null : session.getPrincipal().getName();
    }

    private boolean isStaff(WebSocketSession session) {
        if (session.getPrincipal() == null) {
            return false;
        }
        return session.getPrincipal() instanceof org.springframework.security.core.Authentication auth
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                || a.getAuthority().equals("ROLE_STAFF"));
    }

    private String json(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    @Scheduled(fixedRate = 30000)
    public void heartbeat() {
        for (Set<WebSocketSession> sessions : sessionsByEmail.values()) {
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    send(session, "PING");
                }
            }
        }
    }
}
