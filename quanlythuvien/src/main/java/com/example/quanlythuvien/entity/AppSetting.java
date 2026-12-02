package com.example.quanlythuvien.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cau_hinh")
@Getter
@Setter
@NoArgsConstructor
public class AppSetting extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String khoa;

    @Column(length = 1500)
    private String giaTri;

    @Column(length = 500)
    private String moTa;

    @Column(length = 80)
    private String nhom;

    @Column(length = 30)
    private String kieu = "text";

    private int thuTu = 0;
}
