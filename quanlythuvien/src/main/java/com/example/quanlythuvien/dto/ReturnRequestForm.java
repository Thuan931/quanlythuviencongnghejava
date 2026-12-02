package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReturnRequestForm {

    @NotBlank(message = "Vui lòng nhập địa chỉ thu hồi sách")
    @Size(max = 500)
    private String diaChiTra;

    @Size(max = 500)
    private String ghiChu;
}
