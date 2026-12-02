package com.example.quanlythuvien.enums;

public enum Role {
    ADMIN("Quản trị viên"),
    STAFF("Nhân viên"),
    CUSTOMER("Độc giả");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
