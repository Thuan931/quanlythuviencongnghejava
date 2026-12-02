package com.example.quanlythuvien.enums;

public enum WalletTxType {
    TOP_UP("Nạp tiền", "bi-plus-circle", true),
    WITHDRAW("Rút tiền", "bi-arrow-up-right-circle", false),
    RENTAL_FEE("Phí thuê sách", "bi-book", false),
    SHIPPING_FEE("Phí vận chuyển", "bi-truck", false),
    EBOOK_PURCHASE("Mua sách điện tử", "bi-tablet", false),
    REFUND("Hoàn tiền", "bi-arrow-counterclockwise", true),
    DAMAGE_PENALTY("Phạt hư hỏng", "bi-exclamation-triangle", false),
    LATE_PENALTY("Phạt trễ hạn", "bi-clock-history", false),
    DEPOSIT_RECEIVED("Nhận tiền cọc", "bi-shield-check", true),
    DEPOSIT_REFUND("Hoàn tiền cọc", "bi-shield-check", true),
    ADJUSTMENT("Điều chỉnh", "bi-sliders", true);

    private final String label;
    private final String icon;
    private final boolean defaultCredit;

    WalletTxType(String label, String icon, boolean defaultCredit) {
        this.label = label;
        this.icon = icon;
        this.defaultCredit = defaultCredit;
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }

    public boolean isDefaultCredit() {
        return defaultCredit;
    }
}
