package com.example.quanlythuvien.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ReportData(
        LocalDate tuNgay,
        LocalDate denNgay,
        BigDecimal doanhThuThue,
        BigDecimal doanhThuEbook,
        BigDecimal doanhThuPhat,
        BigDecimal tongDoanhThu,
        long soDonThue,
        long soDonEbook,
        long khachMoi,
        List<RevenuePoint> doanhThuTheoNgay,
        List<TopBookRow> sachBanChay,
        List<CategoryRevenue> doanhThuTheoTheLoai,
        Map<String, Long> trangThaiDon,
        List<TopCustomerRow> khachHangThanhToanNhieu
) {
}
