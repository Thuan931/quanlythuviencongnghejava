package com.example.quanlythuvien.enums;

public enum ShippingMethod {
    STANDARD("Giao tiêu chuẩn", "3 - 5 ngày", "bi-box-seam"),
    EXPRESS("Giao nhanh", "1 - 2 ngày", "bi-lightning-charge");

    private final String label;
    private final String description;
    private final String icon;

    ShippingMethod(String label, String description, String icon) {
        this.label = label;
        this.description = description;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public String getIcon() {
        return icon;
    }
}
