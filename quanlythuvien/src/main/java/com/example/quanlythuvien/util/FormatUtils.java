package com.example.quanlythuvien.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component("fmt")
public class FormatUtils {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    public String money(BigDecimal value) {
        if (value == null) {
            value = BigDecimal.ZERO;
        }
        DecimalFormat df = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(VI));
        return df.format(value) + " ₫";
    }

    public String money(long value) {
        return money(BigDecimal.valueOf(value));
    }

    public String number(long value) {
        DecimalFormat df = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(VI));
        return df.format(value);
    }

    public String percent(double value) {
        DecimalFormat df = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(VI));
        return df.format(value) + "%";
    }

    public String date(LocalDate value) {
        return value == null ? "—" : DATE.format(value);
    }

    public String date(LocalDateTime value) {
        return value == null ? "—" : DATE.format(value);
    }

    public String dateTime(LocalDateTime value) {
        return value == null ? "—" : DATETIME.format(value);
    }

    public String time(LocalDateTime value) {
        return value == null ? "—" : value.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public String timeAgo(LocalDateTime value) {
        if (value == null) {
            return "";
        }
        Duration duration = Duration.between(value, LocalDateTime.now());
        long minutes = Math.abs(duration.toMinutes());
        if (minutes < 1) {
            return "vừa xong";
        }
        if (minutes < 60) {
            return minutes + " phút trước";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " giờ trước";
        }
        long days = hours / 24;
        if (days < 30) {
            return days + " ngày trước";
        }
        return DATE.format(value);
    }

    public String stars(double score) {
        int rounded = (int) Math.round(score);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(i <= rounded ? "★" : "☆");
        }
        return sb.toString();
    }

    public String initials(String name) {
        return TextUtils.initials(name);
    }

    public String truncate(String value, int max) {
        return TextUtils.truncate(value, max);
    }

    public String soNgay(int days) {
        return days + " ngày";
    }
}
