package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.ItemCondition;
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
@Table(name = "chi_tiet_don_thue")
@Getter
@Setter
@NoArgsConstructor
public class RentalOrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "don_thue_id", nullable = false)
    private RentalOrder donThue;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sach_id", nullable = false)
    private Book sach;

    @Column(nullable = false)
    private int soLuong = 1;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal giaBia = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal phiThue = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal tienCoc = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ItemCondition tinhTrangTra = ItemCondition.CHUA_TRA;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal phiHuHong = BigDecimal.ZERO;

    @Column(length = 500)
    private String ghiChuTra;

    private LocalDateTime ngayTra;
}
