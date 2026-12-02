package com.example.quanlythuvien.enums;

public enum PaymentMethod {
    WALLET("Ví BookNest", "bi-wallet2"),
    BANK_TRANSFER("Chuyển khoản VietQR", "bi-qr-code"),
    VNPAY("Cổng thanh toán VNPay Sandbox", "bi-credit-card-2-front");

    private final String label;
    private final String icon;

    PaymentMethod(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }
}
