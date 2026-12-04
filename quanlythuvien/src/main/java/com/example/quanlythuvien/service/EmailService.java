package com.example.quanlythuvien.service;

import com.example.quanlythuvien.exception.BusinessException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Gửi email OTP xác thực Gmail và thông báo giao dịch qua SMTP (hỗ trợ cấu hình động trong Cài đặt).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final SettingService settingService;

    @Value("${spring.mail.host:smtp.gmail.com}")
    private String defaultHost;

    @Value("${spring.mail.port:587}")
    private int defaultPort;

    @Value("${spring.mail.username:}")
    private String defaultUsername;

    @Value("${spring.mail.password:}")
    private String defaultPassword;

    public boolean isConfigured() {
        return !resolveUsername().isBlank() && !resolvePassword().isBlank();
    }

    public String resolveUsername() {
        String configured = settingService.get(SettingsKeys.SMTP_USERNAME, "").trim();
        return configured.isBlank() ? defaultUsername.trim() : configured;
    }

    private String resolvePassword() {
        String configured = settingService.get(SettingsKeys.SMTP_PASSWORD, "").trim();
        return configured.isBlank() ? defaultPassword.trim() : configured;
    }

    private String resolveHost() {
        String configured = settingService.get(SettingsKeys.SMTP_HOST, "").trim();
        return configured.isBlank() ? defaultHost : configured;
    }

    private int resolvePort() {
        return settingService.getInt(SettingsKeys.SMTP_PORT, defaultPort);
    }

    public void sendOtp(String toEmail, String hoTen, String otp) {
        if (!isConfigured()) {
            throw new BusinessException("Chưa cấu hình tài khoản SMTP gửi email.");
        }
        String brand = settingService.get(SettingsKeys.SITE_NAME, "BookNest");
        String subject = "[" + brand + "] Mã xác thực Gmail của bạn: " + otp;
        String safeName = hoTen == null || hoTen.isBlank() ? toEmail : hoTen.trim();
        String html = """
                <div style="font-family:Arial,sans-serif;max-width:520px;margin:0 auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px;">
                  <h2 style="color:#0f766e;margin-top:0;">%s - Xác thực tài khoản</h2>
                  <p>Xin chào <strong>%s</strong>,</p>
                  <p>Mã OTP xác thực địa chỉ Gmail của bạn là:</p>
                  <div style="font-size:30px;font-weight:bold;letter-spacing:6px;color:#0f172a;background:#f0fdfa;padding:14px 20px;border-radius:8px;text-align:center;margin:16px 0;">
                    %s
                  </div>
                  <p style="color:#475569;font-size:13px;">Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho người khác.</p>
                </div>
                """.formatted(escapeHtml(brand), escapeHtml(safeName), escapeHtml(otp));
        sendHtml(toEmail, subject, html);
    }

    public void sendHtml(String toEmail, String subject, String htmlContent) {
        try {
            JavaMailSenderImpl sender = new JavaMailSenderImpl();
            sender.setHost(resolveHost());
            sender.setPort(resolvePort());
            sender.setUsername(resolveUsername());
            sender.setPassword(resolvePassword());
            sender.setDefaultEncoding(StandardCharsets.UTF_8.name());

            Properties props = sender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.connectiontimeout", "5000");
            props.put("mail.smtp.timeout", "5000");
            props.put("mail.smtp.writetimeout", "5000");

            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(resolveUsername(), settingService.get(SettingsKeys.SITE_NAME, "BookNest"));
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            sender.send(message);
            log.info("Đã gửi email '{}' tới {}", subject, toEmail);
        } catch (Exception ex) {
            log.warn("Không gửi được email tới {}: {}", toEmail, ex.getMessage());
            throw new BusinessException("Không gửi được email xác thực qua SMTP: " + ex.getMessage());
        }
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
