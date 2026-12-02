package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.BookStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "sach", indexes = {
        @Index(name = "idx_sach_the_loai", columnList = "the_loai_id"),
        @Index(name = "idx_sach_ma_sach", columnList = "ma_sach", unique = true),
        @Index(name = "idx_sach_ten", columnList = "ten_sach")
})
@Getter
@Setter
@NoArgsConstructor
public class Book extends BaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String maSach;

    @Column(nullable = false, length = 300)
    private String tenSach;

    @Column(length = 200)
    private String tacGia;

    @Column(length = 200)
    private String nhaXuatBan;

    private Integer namXuatBan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "the_loai_id")
    private Category theLoai;

    @Column(nullable = false)
    private int soLuongTong = 0;

    @Column(nullable = false)
    private int soLuongCon = 0;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal giaBia = BigDecimal.ZERO;

    @Column(precision = 18, scale = 0)
    private BigDecimal giaBanEbook;

    @Column(length = 500)
    private String hinhAnh;

    @Column(columnDefinition = "TEXT")
    private String moTa;

    private Integer soTrang;

    @Column(length = 500)
    private String fileEbook;

    @Column(nullable = false)
    private boolean coEbook = false;

    @Column(nullable = false)
    private boolean choThue = true;

    @Column(nullable = false)
    private boolean choMua = true;

    // Cột cũ còn tồn tại trong một số cơ sở dữ liệu đã nâng cấp; giữ lại để INSERT không lỗi.
    @Column(nullable = false)
    private boolean choBan = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookStatus trangThai = BookStatus.ACTIVE;

    @Column(nullable = false)
    private long luotXem = 0;

    @Column(nullable = false)
    private long luotThue = 0;

    @Column(nullable = false)
    private double diemTrungBinh = 0;

    @Column(nullable = false)
    private int soDanhGia = 0;

    @Version
    private Long version;

    public boolean isConSach() {
        return soLuongCon > 0;
    }

    public int getPhanTramTonKho() {
        if (soLuongTong <= 0) {
            return 0;
        }
        return (int) Math.round(soLuongCon * 100.0 / soLuongTong);
    }
}
