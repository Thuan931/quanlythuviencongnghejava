package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.OrderType;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.enums.PaymentStatus;
import com.example.quanlythuvien.enums.ShippingMethod;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "don_thue", indexes = {
        @Index(name = "idx_don_thue_nguoi_dung", columnList = "nguoi_dung_id"),
        @Index(name = "idx_don_thue_trang_thai", columnList = "trang_thai"),
        @Index(name = "idx_don_thue_ma_don", columnList = "ma_don", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
public class RentalOrder extends BaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String maDon;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderType loaiDon = OrderType.RENTAL;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private User nguoiDung;

    @Column(nullable = false, length = 120)
    private String nguoiNhan;

    @Column(nullable = false, length = 20)
    private String soDienThoai;

    @Column(nullable = false, length = 500)
    private String diaChiGiao;

    @Column(length = 500)
    private String ghiChu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod phuongThucThanhToan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShippingMethod phuongThucVanChuyen;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal phiVanChuyen = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean thanhToanVanChuyenKhiNhanHang = false;

    @Column(nullable = false)
    private boolean daThuPhiVanChuyenCod = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus trangThai = OrderStatus.PENDING_PAYMENT;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus trangThaiThanhToan = PaymentStatus.UNPAID;

    @Column(nullable = false)
    private int soNgayThue = 14;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal tongTienThue = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal tongTienCoc = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal tongThanhToan = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal phiPhat = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal phiPhatConNo = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean daThanhToanPhat = true;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal tienHoanCoc = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean cocDaThu = false;

    @Column(nullable = false)
    private boolean cocTrongVi = false;

    @Column(nullable = false)
    private boolean khachBaoDaChuyen = false;

    private LocalDateTime ngayThanhToan;
    private LocalDateTime ngayXacNhan;
    private LocalDateTime ngayDongGoi;
    private LocalDateTime ngayGiao;
    private LocalDateTime ngayHenTra;
    private LocalDateTime ngayYeuCauTra;
    private LocalDateTime ngayTraThucTe;
    private LocalDateTime ngayHoanTat;
    private LocalDateTime lanNhacTraCuoi;

    @Column(length = 500)
    private String lyDoHuy;

    @Column(length = 1000)
    private String ghiChuNoiBo;

    @Column(length = 500)
    private String diaChiTra;

    @Column(length = 40)
    private String maVanDon;

    @Column(length = 40)
    private String maVanDonTra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_vien_xu_ly_id")
    private User nhanVienXuLy;

    @OneToMany(mappedBy = "donThue", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<RentalOrderItem> chiTiet = new ArrayList<>();

    @OneToMany(mappedBy = "donThue", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<OrderStatusHistory> lichSu = new ArrayList<>();

    @Version
    private Long version;

    public int getTongSoLuongSach() {
        return chiTiet.stream().mapToInt(RentalOrderItem::getSoLuong).sum();
    }

    public boolean isQuaHan() {
        return trangThai == OrderStatus.DELIVERED
                && ngayHenTra != null
                && ngayHenTra.isBefore(LocalDateTime.now());
    }

    public long getSoNgayTre() {
        if (ngayHenTra == null) {
            return 0;
        }
        LocalDateTime moc = ngayTraThucTe != null ? ngayTraThucTe : LocalDateTime.now();
        long days = ChronoUnit.DAYS.between(ngayHenTra.toLocalDate(), moc.toLocalDate());
        return Math.max(0, days);
    }

    public LocalDate getNgayHenTraDate() {
        return ngayHenTra != null ? ngayHenTra.toLocalDate() : null;
    }

    public boolean isCoTheHuy() {
        return trangThai == OrderStatus.PENDING_PAYMENT
                || trangThai == OrderStatus.PAID
                || trangThai == OrderStatus.CONFIRMED
                || trangThai == OrderStatus.PACKING;
    }

    public boolean isDangThue() {
        return trangThai == OrderStatus.DELIVERED;
    }

    public boolean isMuaSach() {
        return loaiDon == OrderType.PURCHASE;
    }

    public String getDiaChiGiaoRutGon() {
        if (diaChiGiao == null) {
            return "";
        }
        return diaChiGiao.length() > 60 ? diaChiGiao.substring(0, 57) + "..." : diaChiGiao;
    }
}
