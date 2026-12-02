package com.example.quanlythuvien.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "vi")
@Getter
@Setter
@NoArgsConstructor
public class Wallet extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false, unique = true)
    private User nguoiDung;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal soDu = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal tongNap = BigDecimal.ZERO;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal tongRut = BigDecimal.ZERO;

    @Version
    private Long version;
}
