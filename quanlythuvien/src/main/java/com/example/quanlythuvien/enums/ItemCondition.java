package com.example.quanlythuvien.enums;

public enum ItemCondition {
    CHUA_TRA("Chưa trả", "text-bg-secondary"),
    TOT("Tốt", "text-bg-success"),
    HU_HONG("Hư hỏng", "text-bg-warning"),
    MAT("Mất sách", "text-bg-danger");

    private final String label;
    private final String badgeClass;

    ItemCondition(String label, String badgeClass) {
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
