package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.BookCreationMethod;
import com.example.quanlythuvien.enums.BookHistoryAction;
import com.example.quanlythuvien.enums.BookStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "nhat_ky_them_sach", indexes = {
        @Index(name = "idx_nhat_ky_them_sach_ngay_tao", columnList = "ngay_tao"),
        @Index(name = "idx_nhat_ky_them_sach_ma", columnList = "ma_sach"),
        @Index(name = "idx_nhat_ky_them_sach_nhan_vien", columnList = "nguoi_tao_id")
})
@Getter
@Setter
@NoArgsConstructor
public class BookCreationLog extends BaseEntity {

    @Column(name = "nguoi_tao_id")
    private Long nguoiTaoId;

    @Column(name = "nguoi_tao_ten", nullable = false, length = 120)
    private String nguoiTaoTen;

    @Column(name = "nguoi_tao_email", nullable = false, length = 160)
    private String nguoiTaoEmail;

    @Column(name = "sach_id")
    private Long sachId;

    @Enumerated(EnumType.STRING)
    @Column(name = "cach_tao", nullable = false, length = 20)
    private BookCreationMethod cachTao;

    @Enumerated(EnumType.STRING)
    @Column(name = "hanh_dong", length = 20)
    private BookHistoryAction hanhDong;

    @Column(name = "ma_sach", nullable = false, length = 40)
    private String maSach;

    @Column(name = "ten_sach", nullable = false, length = 300)
    private String tenSach;

    @Column(length = 200)
    private String tacGia;

    @Column(name = "nha_xuat_ban", length = 200)
    private String nhaXuatBan;

    @Column(name = "the_loai", length = 120)
    private String theLoai;

    private Integer namXuatBan;
    private Integer soTrang;
    private Integer soLuongTong;
    private Integer soLuongCon;
    private Long luotThue;
    private Double diemTrungBinh;
    private Integer soDanhGia;

    @Column(precision = 18, scale = 0)
    private BigDecimal giaBia;

    @Column(name = "gia_ban_ebook", precision = 18, scale = 0)
    private BigDecimal giaBanEbook;

    @Column(length = 500)
    private String hinhAnh;

    @Column(name = "file_ebook", length = 500)
    private String fileEbook;

    @Column(nullable = false)
    private boolean choThue;

    @Column(nullable = false)
    private boolean coEbook;

    private Boolean choMua;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_sach", length = 20)
    private BookStatus trangThaiSach;

    @Column(columnDefinition = "TEXT")
    private String moTa;

    @Column(name = "thay_doi", columnDefinition = "TEXT")
    private String thayDoi;
}
