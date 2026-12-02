package com.example.quanlythuvien.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "the_loai")
@Getter
@Setter
@NoArgsConstructor
public class Category extends BaseEntity {

    @Column(nullable = false, unique = true, length = 120)
    private String tenTheLoai;

    @Column(length = 500)
    private String moTa;

    @Column(length = 80)
    private String icon = "bi-book";

    @Column(nullable = false)
    private int thuTu = 0;

    @OneToMany(mappedBy = "theLoai")
    private List<Book> sach = new ArrayList<>();
}
