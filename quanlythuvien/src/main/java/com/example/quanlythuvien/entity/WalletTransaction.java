package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.WalletTxType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "giao_dich_vi", indexes = {
        @Index(name = "idx_giao_dich_vi_vi", columnList = "vi_id"),
        @Index(name = "idx_giao_dich_vi_ngay", columnList = "ngay_tao")
})
@Getter
@Setter
@NoArgsConstructor
public class WalletTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vi_id", nullable = false)
    private Wallet vi;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private WalletTxType loai;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal soTien;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal soDuSau;

    @Column(length = 50)
    private String maThamChieu;

    @Column(length = 500)
    private String moTa;
}
