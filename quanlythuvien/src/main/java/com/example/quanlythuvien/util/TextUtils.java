package com.example.quanlythuvien.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TextUtils {

    private static final Pattern MARKS = Pattern.compile("\\p{M}");
    private static final Pattern SPECIAL = Pattern.compile("[^A-Za-z0-9 ]");

    private TextUtils() {
    }

    public static String removeDiacritics(String value) {
        if (value == null) {
            return "";
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD);
        normalized = MARKS.matcher(normalized).replaceAll("");
        return normalized.replace('đ', 'd').replace('Đ', 'D');
    }

    public static String upperNoAccent(String value) {
        return removeDiacritics(value).toUpperCase(Locale.ROOT).trim();
    }

    public static String bankContent(String value, int maxLength) {
        String s = upperNoAccent(value).replaceAll("\\s+", " ");
        s = SPECIAL.matcher(s).replaceAll("");
        s = s.replaceAll("\\s+", " ").trim();
        if (s.length() > maxLength) {
            s = s.substring(0, maxLength).trim();
        }
        return s;
    }

    public static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "BN";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[parts.length - 2].charAt(0) + "" + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    public static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 1)) + "…";
    }

    public static String safeFileName(String name) {
        if (name == null) {
            return "file";
        }
        String cleaned = removeDiacritics(name).replaceAll("[^A-Za-z0-9._-]", "_");
        return cleaned.isBlank() ? "file" : cleaned;
    }
}
