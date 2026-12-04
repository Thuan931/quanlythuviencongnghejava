package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.BankInfo;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.util.TextUtils;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QrService {

    private final SettingService settingService;

    public BankInfo getBankInfo() {
        return new BankInfo(
                settingService.get(SettingsKeys.BANK_CODE, "Vietcombank"),
                settingService.get(SettingsKeys.BANK_BIN, "970436"),
                settingService.get(SettingsKeys.BANK_ACCOUNT, "0123456789"),
                settingService.get(SettingsKeys.BANK_ACCOUNT_NAME, "THU VIEN BOOKNEST"),
                settingService.get(SettingsKeys.BANK_BRANCH, "Hà Nội")
        );
    }

    public String vietQrQuickLink(long amount, String content) {
        BankInfo bank = getBankInfo();
        if (!bank.hopLe()) {
            return "";
        }
        String bin = digits(bank.bin());
        String account = bank.soTaiKhoan().replaceAll("\\s+", "");
        String addInfo = TextUtils.bankContent(content, 40);
        String accountName = TextUtils.upperNoAccent(bank.tenChuTaiKhoan());
        return "https://img.vietqr.io/image/" + bin + "-" + account + "-compact2.png"
                + "?amount=" + Math.max(0, amount)
                + "&addInfo=" + URLEncoder.encode(addInfo, StandardCharsets.UTF_8)
                + "&accountName=" + URLEncoder.encode(accountName, StandardCharsets.UTF_8);
    }

    public byte[] generatePng(long amount, String content) {
        try {
            String payload = buildPayload(amount, content);
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 440, 440, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException ex) {
            throw new BusinessException("Không tạo được mã QR: " + ex.getMessage());
        }
    }

    public String buildPayload(long amount, String content) {
        BankInfo bank = getBankInfo();
        if (!bank.hopLe()) {
            throw new BusinessException("Chưa cấu hình tài khoản ngân hàng nhận thanh toán.");
        }
        String bankBin = digits(bank.bin());
        String account = bank.soTaiKhoan().replaceAll("\\s+", "");
        String merchantName = TextUtils.upperNoAccent(bank.tenChuTaiKhoan());
        if (merchantName.length() > 25) {
            merchantName = merchantName.substring(0, 25).trim();
        }
        String addInfo = TextUtils.bankContent(content, 40);
        String beneficiary = tlv("00", bankBin) + tlv("01", account);
        String merchantAccount = tlv("00", "A000000727")
                + tlv("01", beneficiary)
                + tlv("02", "QRIBFTTA");

        StringBuilder payload = new StringBuilder();
        payload.append(tlv("00", "01"));
        payload.append(tlv("01", "12"));
        payload.append(tlv("38", merchantAccount));
        payload.append(tlv("53", "704"));
        if (amount > 0) {
            payload.append(tlv("54", String.valueOf(amount)));
        }
        payload.append(tlv("58", "VN"));
        payload.append(tlv("59", merchantName));
        payload.append(tlv("60", "HA NOI"));
        if (!addInfo.isBlank()) {
            payload.append(tlv("62", tlv("08", addInfo)));
        }
        String withoutCrc = payload + "6304";
        return withoutCrc + crc16(withoutCrc);
    }

    private String tlv(String id, String value) {
        String safe = value == null ? "" : value;
        int length = safe.getBytes(StandardCharsets.UTF_8).length;
        return id + String.format("%02d", length) + safe;
    }

    private String digits(String value) {
        return value == null ? "" : value.replaceAll("[^0-9]", "");
    }

    private String crc16(String data) {
        int crc = 0xFFFF;
        byte[] bytes = data.getBytes(StandardCharsets.UTF_8);
        for (byte b : bytes) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) {
                if ((crc & 0x8000) != 0) {
                    crc = (crc << 1) ^ 0x1021;
                } else {
                    crc <<= 1;
                }
                crc &= 0xFFFF;
            }
        }
        return String.format("%04X", crc);
    }
}
