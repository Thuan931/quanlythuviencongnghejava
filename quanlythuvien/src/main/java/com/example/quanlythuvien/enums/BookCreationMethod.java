package com.example.quanlythuvien.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BookCreationMethod {
    FORM("Thủ công"),
    EXCEL("Excel"),
    EBOOK_UPLOAD("Tải Ebook PDF"),
    VISIBILITY("Đổi trạng thái"),
    STOCK_IMPORT("Phiếu nhập kho"),
    ORDER("Đơn thuê / trả"),
    REVIEW("Đánh giá"),
    SOCKET("Giao dịch Socket"),
    DELETE("Xóa sách");

    private final String label;
}
