package com.example.quanlythuvien.dto;

import com.example.quanlythuvien.entity.CartItem;

import java.math.BigDecimal;
import java.util.List;

public record CartTotals(
        List<CartItem> items,
        BigDecimal rentalFee,
        BigDecimal deposit,
        BigDecimal shippingFee,
        BigDecimal total,
        BigDecimal walletAvailable,
        boolean duSoDu
) {
}
