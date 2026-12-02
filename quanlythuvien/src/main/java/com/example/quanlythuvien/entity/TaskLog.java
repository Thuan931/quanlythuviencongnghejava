package com.example.quanlythuvien.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "nhat_ky_tac_vu")
@Getter
@Setter
@NoArgsConstructor
public class TaskLog extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String tenTacVu;

    @Column(length = 120)
    private String tenLuong;

    @Column(nullable = false, length = 30)
    private String trangThai = "THANH_CONG";

    @Column(length = 1500)
    private String thongDiep;

    @Column(nullable = false)
    private long thoiGianXuLy = 0;
}
