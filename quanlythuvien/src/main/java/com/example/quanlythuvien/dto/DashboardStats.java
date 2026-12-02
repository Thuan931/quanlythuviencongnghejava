package com.example.quanlythuvien.dto;

import java.math.BigDecimal;

public record DashboardStats(
        BigDecimal doanhThuHomNay,
        BigDecimal doanhThuThang,
        BigDecimal doanhThuTong,
        long donChoXacNhan,
        long donDangThue,
        long donQuaHan,
        long tongSach,
        long tongDocGia,
        long tongEbook,
        long napTienChoDuyet,
        long rutTienChoDuyet,
        long danhGiaChoDuyet,
        BigDecimal tongSoDuVi,
        BigDecimal giaTriKho
) {
}
