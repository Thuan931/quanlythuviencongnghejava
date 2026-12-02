package com.example.quanlythuvien.enums;

public enum PaymentStatus {
    UNPAID("Chưa thanh toán", "text-bg-warning"),
    PAID("Đã thanh toán", "text-bg-success"),
    REFUNDED("Đã hoàn tiền", "text-bg-secondary"),
    COD_PENDING("Chờ thu phí ship", "text-bg-warning"),
    COD_COLLECTED("Đã thu phí ship", "text-bg-success");

    private final String label;
    private final String badgeClass;

    PaymentStatus(String label, String badgeClass) {
        this.label = label;
        this.badgeClass = badgeClass;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }
}
