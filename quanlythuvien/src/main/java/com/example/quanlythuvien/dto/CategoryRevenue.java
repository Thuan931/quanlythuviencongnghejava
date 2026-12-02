package com.example.quanlythuvien.dto;

import java.math.BigDecimal;

public record CategoryRevenue(
        String tenTheLoai,
        BigDecimal doanhThu,
        long soLuong
) {
}
