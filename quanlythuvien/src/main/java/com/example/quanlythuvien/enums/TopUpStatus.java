package com.example.quanlythuvien.enums;

public enum TopUpStatus {
    PENDING("Chờ thanh toán", "text-bg-warning"),
    CUSTOMER_REPORTED("Khách báo đã chuyển", "text-bg-info"),
    CONFIRMED("Đã xác nhận", "text-bg-success"),
    CANCELLED("Đã hủy", "text-bg-danger");

    private final String label;
    private final String badgeClass;

    TopUpStatus(String label, String badgeClass) {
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
