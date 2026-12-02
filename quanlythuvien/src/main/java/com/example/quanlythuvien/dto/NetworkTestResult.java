package com.example.quanlythuvien.dto;

import java.util.List;

public record NetworkTestResult(
        int soClient,
        int thanhCong,
        int thatBai,
        long thoiGianMs,
        List<String> nhatKy
) {
}
