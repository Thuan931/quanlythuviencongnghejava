package com.example.quanlythuvien.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BookHistoryAction {
    ADDED("Thêm mới"),
    UPDATED("Cập nhật"),
    DELETED("Xóa");

    private final String label;
}
