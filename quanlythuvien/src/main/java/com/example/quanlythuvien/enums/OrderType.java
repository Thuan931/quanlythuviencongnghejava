package com.example.quanlythuvien.enums;

public enum OrderType {
    RENTAL("Thuê sách"),
    PURCHASE("Mua sách");

    private final String label;

    OrderType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
