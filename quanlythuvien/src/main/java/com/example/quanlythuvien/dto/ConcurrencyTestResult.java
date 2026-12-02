package com.example.quanlythuvien.dto;

import java.math.BigDecimal;
import java.util.List;

public record ConcurrencyTestResult(
        String tenBaiTest,
        int soLuongTacVu,
        int thanhCong,
        int thatBai,
        long thoiGianMs,
        String giaTriBanDau,
        String giaTriCuoi,
        String ketQuaMongDoi,
        boolean dat,
        List<String> nhatKy,
        List<String> tenLuong
) {
}
