package com.example.quanlythuvien.dto;

import java.math.BigDecimal;

public record TopCustomerRow(
        String hoTen,
        String email,
        long soDon,
        BigDecimal tongChi
) {
}
