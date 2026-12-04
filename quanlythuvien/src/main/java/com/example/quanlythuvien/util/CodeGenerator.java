package com.example.quanlythuvien.util;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class CodeGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyMMdd");
    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private CodeGenerator() {
    }

    public static String orderCode() {
        return "TH" + LocalDateTime.now().format(DAY) + "-" + randomPart(5);
    }

    public static String ebookCode() {
        return "EB" + LocalDateTime.now().format(DAY) + "-" + randomPart(5);
    }

    public static String topUpCode() {
        return "NT" + LocalDateTime.now().format(DAY) + "-" + randomPart(5);
    }

    public static String withdrawCode() {
        return "RT" + LocalDateTime.now().format(DAY) + "-" + randomPart(5);
    }

    public static String otpCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    public static String randomPart(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}
