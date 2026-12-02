package com.example.quanlythuvien.enums;

public enum BookStatus {
    ACTIVE("Đang cho thuê", "text-bg-success"),
    HIDDEN("Tạm ẩn", "text-bg-secondary");

    private final String label;
    private final String badgeClass;

    BookStatus(String label, String badgeClass) {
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
