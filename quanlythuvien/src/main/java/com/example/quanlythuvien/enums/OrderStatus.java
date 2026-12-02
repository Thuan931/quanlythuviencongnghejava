package com.example.quanlythuvien.enums;

public enum OrderStatus {
    PENDING_PAYMENT("Chờ thanh toán", "text-bg-warning", "bi-hourglass-split"),
    PAID("Đã thanh toán", "text-bg-info", "bi-credit-card-check"),
    CONFIRMED("Đã xác nhận", "text-bg-primary", "bi-check2-circle"),
    PACKING("Đang đóng gói", "text-bg-primary", "bi-box-seam"),
    SHIPPING("Đang giao", "text-bg-info", "bi-truck"),
    DELIVERED("Đang thuê", "text-bg-success", "bi-book"),
    RETURN_REQUESTED("Yêu cầu trả sách", "text-bg-warning", "bi-arrow-return-left"),
    RETURNING("Đang thu hồi", "text-bg-info", "bi-truck-flatbed"),
    RETURNED("Đã hoàn tất", "text-bg-success", "bi-check2-all"),
    CANCELLED("Đã hủy", "text-bg-danger", "bi-x-circle");

    private final String label;
    private final String badgeClass;
    private final String icon;

    OrderStatus(String label, String badgeClass, String icon) {
        this.label = label;
        this.badgeClass = badgeClass;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public String getIcon() {
        return icon;
    }

    public boolean isActiveRental() {
        return this == PAID || this == CONFIRMED || this == PACKING || this == SHIPPING
                || this == DELIVERED || this == RETURN_REQUESTED || this == RETURNING;
    }

    public boolean isFinished() {
        return this == RETURNED || this == CANCELLED;
    }
}
