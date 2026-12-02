package com.example.quanlythuvien.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "nhat_ky_mang")
@Getter
@Setter
@NoArgsConstructor
public class NetworkLog extends BaseEntity {

    @Column(length = 60)
    private String diaChiIp;

    @Column(length = 40)
    private String congCu;

    @Column(length = 500)
    private String lenh;

    @Column(length = 1000)
    private String ketQua;

    @Column(nullable = false)
    private boolean thanhCong = true;

    @Column(nullable = false)
    private long thoiGianXuLy = 0;

    @Column(length = 160)
    private String nguoiDung;
}
