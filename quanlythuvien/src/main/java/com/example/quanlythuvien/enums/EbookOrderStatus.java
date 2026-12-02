package com.example.quanlythuvien.enums;

public enum EbookOrderStatus {
    PENDING_PAYMENT("Chờ thanh toán", "text-bg-warning"),
    PAID("Đã thanh toán", "text-bg-success"),
    CANCELLED("Đã hủy", "text-bg-danger");

    private final String label;
    private final String badgeClass;

    EbookOrderStatus(String label, String badgeClass) {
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
