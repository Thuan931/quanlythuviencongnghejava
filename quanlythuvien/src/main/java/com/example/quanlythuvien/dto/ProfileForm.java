package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProfileForm {

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(max = 120)
    private String hoTen;

    @Pattern(regexp = "^$|^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String soDienThoai;

    @Size(max = 500)
    private String diaChi;

    @Size(max = 120)
    private String tenNganHang;

    @Size(max = 60)
    private String soTaiKhoan;

    @Size(max = 160)
    private String chuTaiKhoan;
}
