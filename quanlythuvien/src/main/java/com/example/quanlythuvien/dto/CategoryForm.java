package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategoryForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập tên thể loại")
    @Size(max = 120, message = "Tên thể loại tối đa 120 ký tự")
    private String tenTheLoai;

    @Size(max = 500)
    private String moTa;

    @Size(max = 80)
    private String icon = "bi-book";

    private int thuTu = 0;
}
