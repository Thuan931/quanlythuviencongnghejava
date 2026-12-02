package com.example.quanlythuvien.dto;

import java.math.BigDecimal;

public record RevenuePoint(String label, BigDecimal amount) {
    public String getNhan() {
        return label;
    }

    public BigDecimal getDoanhThu() {
        return amount;
    }
}
