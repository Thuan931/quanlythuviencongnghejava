package com.example.quanlythuvien.service;

import com.example.quanlythuvien.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.TreeMap;

/**
 * Tích hợp cổng thanh toán VNPay Sandbox chuẩn HMAC-SHA512 (kèm trang mô phỏng sandbox nội bộ khi chưa điền khóa).
 */
@Service
@RequiredArgsConstructor
public class VnPayService {

    private static final DateTimeFormatter VNP_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final SettingService settingService;

    @Value("${app.vnpay.tmn-code:}")
    private String defaultTmnCode;

    @Value("${app.vnpay.hash-secret:}")
    private String defaultHashSecret;

    @Value("${app.vnpay.url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}")
    private String defaultPayUrl;

    public boolean isRealSandboxConfigured() {
        return !resolveTmnCode().isBlank() && !resolveHashSecret().isBlank();
    }

    public String resolveTmnCode() {
        String configured = settingService.get(SettingsKeys.VNPAY_TMN_CODE, "").trim();
        return configured.isBlank() ? defaultTmnCode.trim() : configured;
    }

    public String resolveHashSecret() {
        String configured = settingService.get(SettingsKeys.VNPAY_HASH_SECRET, "").trim();
        return configured.isBlank() ? defaultHashSecret.trim() : configured;
    }

    public String resolvePayUrl() {
        String configured = settingService.get(SettingsKeys.VNPAY_URL, "").trim();
        return configured.isBlank() ? defaultPayUrl : configured;
    }

    public String createPaymentUrl(HttpServletRequest request, String txnRef, BigDecimal amountVnd, String orderInfo) {
        String tmnCode = resolveTmnCode();
        String secret = resolveHashSecret();
        if (tmnCode.isBlank() || secret.isBlank()) {
            throw new BusinessException("Chưa cấu hình VNPay Sandbox (vnpay_tmn_code / vnpay_hash_secret).");
        }

        ZonedDateTime now = ZonedDateTime.now(VN_ZONE);
        long amountMultiply100 = Math.max(0L, amountVnd.longValue()) * 100L;

        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", String.valueOf(amountMultiply100));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_OrderInfo", orderInfo);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", buildBaseUrl(request) + "/vnpay/return");
        params.put("vnp_IpAddr", extractClientIp(request));
        params.put("vnp_CreateDate", now.format(VNP_TIME));
        params.put("vnp_ExpireDate", now.plusMinutes(15).format(VNP_TIME));

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isBlank()) {
                continue;
            }
            if (!hashData.isEmpty()) {
                hashData.append('&');
                query.append('&');
            }
            String encKey = enc(entry.getKey());
            String encVal = enc(entry.getValue());
            hashData.append(entry.getKey()).append('=').append(encVal);
            query.append(encKey).append('=').append(encVal);
        }
        String secureHash = hmacSha512(secret, hashData.toString());
        return resolvePayUrl() + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    public boolean verifySignature(Map<String, String> params) {
        String receivedHash = params.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) {
            return false;
        }
        String secret = resolveHashSecret();
        if (secret.isBlank()) {
            return false;
        }
        Map<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            if ("vnp_SecureHash".equals(key) || "vnp_SecureHashType".equals(key)) {
                continue;
            }
            if (entry.getValue() != null && !entry.getValue().isBlank()) {
                sorted.put(key, entry.getValue());
            }
        }
        StringBuilder hashData = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            if (!hashData.isEmpty()) {
                hashData.append('&');
            }
            hashData.append(entry.getKey()).append('=').append(enc(entry.getValue()));
        }
        String expected = hmacSha512(secret, hashData.toString());
        return expected.equalsIgnoreCase(receivedHash);
    }

    public String buildBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean standard = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + host + (standard ? "" : ":" + port) + request.getContextPath();
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String ip = request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(ip) ? "127.0.0.1" : ip;
    }

    private String hmacSha512(String key, String data) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA512");
            hmac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] bytes = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new BusinessException("Không tạo được chữ ký VNPay: " + ex.getMessage());
        }
    }

    private String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.US_ASCII);
    }
}
