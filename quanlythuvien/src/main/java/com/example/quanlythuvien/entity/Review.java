package com.example.quanlythuvien.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "danh_gia", uniqueConstraints = {
        @UniqueConstraint(name = "uk_danh_gia_nguoi_dung_sach", columnNames = {"nguoi_dung_id", "sach_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class Review extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private User nguoiDung;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sach_id", nullable = false)
    private Book sach;

    @Column(nullable = false)
    private int soSao = 5;

    @Column(length = 1500)
    private String noiDung;

    @Column(nullable = false)
    private boolean hienThi = true;

    @Column(length = 1500)
    private String phanHoiAdmin;
}
