package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GoogleOtpForm {

    @NotBlank(message = "Vui lòng nhập mã xác thực")
    @Pattern(regexp = "[0-9]{6}", message = "Mã xác thực gồm 6 chữ số")
    private String maXacThuc;
}
