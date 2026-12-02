package com.example.quanlythuvien.enums;

public enum WithdrawStatus {
    PENDING("Chờ duyệt", "text-bg-warning"),
    APPROVED("Đã chuyển khoản", "text-bg-success"),
    REJECTED("Từ chối", "text-bg-danger");

    private final String label;
    private final String badgeClass;

    WithdrawStatus(String label, String badgeClass) {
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
