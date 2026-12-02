package com.example.quanlythuvien.dto;

public record BankInfo(
        String maNganHang,
        String bin,
        String soTaiKhoan,
        String tenChuTaiKhoan,
        String chiNhanh
) {
    public boolean hopLe() {
        return bin != null && !bin.isBlank() && soTaiKhoan != null && !soTaiKhoan.isBlank();
    }
}
