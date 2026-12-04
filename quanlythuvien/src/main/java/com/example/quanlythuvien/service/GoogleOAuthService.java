package com.example.quanlythuvien.service;

import com.example.quanlythuvien.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Tích hợp đăng nhập Google OAuth 2.0 chuẩn (chuyển hướng sang accounts.google.com để Google xác thực).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GoogleOAuthService {

    public record GoogleUserInfo(String sub, String email, boolean emailVerified, String name, String picture) {
    }

    private final SettingService settingService;
    private final ObjectMapper objectMapper;

    @Value("${app.google.client-id:}")
    private String defaultClientId;

    @Value("${app.google.client-secret:}")
    private String defaultClientSecret;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public boolean isConfigured() {
        return !resolveClientId().isBlank() && !resolveClientSecret().isBlank();
    }

    public String resolveClientId() {
        String configured = settingService.get(SettingsKeys.GOOGLE_CLIENT_ID, "").trim();
        return configured.isBlank() ? defaultClientId.trim() : configured;
    }

    private String resolveClientSecret() {
        String configured = settingService.get(SettingsKeys.GOOGLE_CLIENT_SECRET, "").trim();
        return configured.isBlank() ? defaultClientSecret.trim() : configured;
    }

    public String buildCallbackUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean standardPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        String base = scheme + "://" + host + (standardPort ? "" : ":" + port) + request.getContextPath();
        return base + "/google/callback";
    }

    public String buildAuthorizationUrl(HttpServletRequest request, String state) {
        if (!isConfigured()) {
            throw new BusinessException("Chưa cấu hình Google Client ID và Client Secret.");
        }
        String redirectUri = buildCallbackUrl(request);
        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + enc(resolveClientId())
                + "&redirect_uri=" + enc(redirectUri)
                + "&response_type=code"
                + "&scope=" + enc("openid email profile")
                + "&access_type=online"
                + "&prompt=select_account"
                + "&state=" + enc(state);
    }

    public GoogleUserInfo exchangeCodeAndGetUserInfo(String code, String redirectUri) {
        if (!isConfigured()) {
            throw new BusinessException("Chưa cấu hình Google Client ID và Client Secret.");
        }
        try {
            String form = "code=" + enc(code)
                    + "&client_id=" + enc(resolveClientId())
                    + "&client_secret=" + enc(resolveClientSecret())
                    + "&redirect_uri=" + enc(redirectUri)
                    + "&grant_type=authorization_code";

            HttpRequest tokenReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/token"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> tokenRes = httpClient.send(tokenReq, HttpResponse.BodyHandlers.ofString());
            if (tokenRes.statusCode() < 200 || tokenRes.statusCode() >= 300) {
                log.warn("Google token exchange error {}: {}", tokenRes.statusCode(), tokenRes.body());
                throw new BusinessException("Google từ chối mã xác thực OAuth2. Vui lòng thử lại.");
            }
            JsonNode tokenJson = objectMapper.readTree(tokenRes.body());
            String accessToken = tokenJson.path("access_token").asString("");
            if (accessToken.isBlank()) {
                throw new BusinessException("Không nhận được Access Token từ Google.");
            }

            HttpRequest userReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.googleapis.com/oauth2/v3/userinfo"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + accessToken)
                    .GET()
                    .build();
            HttpResponse<String> userRes = httpClient.send(userReq, HttpResponse.BodyHandlers.ofString());
            if (userRes.statusCode() < 200 || userRes.statusCode() >= 300) {
                log.warn("Google userinfo error {}: {}", userRes.statusCode(), userRes.body());
                throw new BusinessException("Không lấy được thông tin tài khoản từ Google.");
            }

            JsonNode userJson = objectMapper.readTree(userRes.body());
            String email = userJson.path("email").asString("").trim();
            if (email.isBlank()) {
                throw new BusinessException("Tài khoản Google không cung cấp địa chỉ email.");
            }
            return new GoogleUserInfo(
                    userJson.path("sub").asString(""),
                    email,
                    userJson.path("email_verified").asBoolean(true),
                    userJson.path("name").asString(""),
                    userJson.path("picture").asString("")
            );
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Lỗi kết nối Google OAuth2: {}", ex.getMessage());
            throw new BusinessException("Không thể kết nối máy chủ Google OAuth2: " + ex.getMessage());
        }
    }

    private String enc(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
