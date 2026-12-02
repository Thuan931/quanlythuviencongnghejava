package com.example.quanlythuvien.enums;

public enum NotificationType {
    ORDER("Đơn thuê", "bi-bag-check", "text-bg-primary"),
    PAYMENT("Thanh toán", "bi-credit-card", "text-bg-success"),
    EBOOK("Sách điện tử", "bi-tablet", "text-bg-info"),
    SYSTEM("Hệ thống", "bi-bell", "text-bg-secondary"),
    PROMOTION("Khuyến mãi", "bi-gift", "text-bg-warning");

    private final String label;
    private final String icon;
    private final String badgeClass;

    NotificationType(String label, String icon, String badgeClass) {
        this.label = label;
        this.icon = icon;
        this.badgeClass = badgeClass;
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }

    public String getBadgeClass() {
        return badgeClass;
    }
}
