package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.Role;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "nguoi_dung", indexes = {
        @Index(name = "idx_nguoi_dung_vai_tro", columnList = "vai_tro"),
        @Index(name = "idx_nguoi_dung_email", columnList = "email", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
public class User extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String hoTen;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false, length = 255)
    private String matKhau;

    @Column(length = 20)
    private String soDienThoai;

    @Column(length = 500)
    private String diaChi;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role vaiTro = Role.CUSTOMER;

    @Column(nullable = false)
    private boolean daXacThucGoogle = false;

    @Column(nullable = false)
    private boolean daXacThucEmail = false;

    @Column(length = 500)
    private String anhDaiDien;

    @Column(length = 120)
    private String tenNganHang;

    @Column(length = 60)
    private String soTaiKhoan;

    @Column(length = 160)
    private String chuTaiKhoan;

    @Column(length = 1000)
    private String ghiChuNoiBo;

    private LocalDateTime ngayDangNhapCuoi;

    @OneToOne(mappedBy = "nguoiDung", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Wallet vi;

    public String getTenVietTat() {
        if (hoTen == null || hoTen.isBlank()) {
            return "BN";
        }
        String[] parts = hoTen.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[parts.length - 2].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    public void ganVi(Wallet wallet) {
        this.vi = wallet;
        if (wallet != null) {
            wallet.setNguoiDung(this);
        }
    }
}
