package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GoogleEmailForm {

    @NotBlank(message = "Vui lòng nhập địa chỉ Gmail")
    @Email(message = "Địa chỉ Gmail không hợp lệ")
    private String email;

    @NotBlank(message = "Vui lòng nhập họ tên")
    private String hoTen;
}
