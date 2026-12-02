package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.EbookOrderStatus;
import com.example.quanlythuvien.enums.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "don_ebook")
@Getter
@Setter
@NoArgsConstructor
public class EbookOrder extends BaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String maDon;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private User nguoiDung;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sach_id", nullable = false)
    private Book sach;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal gia = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod phuongThucThanhToan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EbookOrderStatus trangThai = EbookOrderStatus.PENDING_PAYMENT;

    @Column(nullable = false)
    private boolean khachBaoDaChuyen = false;

    private LocalDateTime ngayThanhToan;
}
