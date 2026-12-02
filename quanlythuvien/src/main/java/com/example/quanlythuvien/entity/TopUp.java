package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.TopUpStatus;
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
@Table(name = "nap_tien")
@Getter
@Setter
@NoArgsConstructor
public class TopUp extends BaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String maGiaoDich;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private User nguoiDung;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal soTien = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TopUpStatus trangThai = TopUpStatus.PENDING;

    @Column(length = 500)
    private String noiDung;

    private LocalDateTime ngayXacNhan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_xac_nhan_id")
    private User nguoiXacNhan;
}
