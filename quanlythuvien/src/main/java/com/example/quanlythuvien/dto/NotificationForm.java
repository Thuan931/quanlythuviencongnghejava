package com.example.quanlythuvien.dto;

import com.example.quanlythuvien.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NotificationForm {

    @NotBlank(message = "Vui lòng nhập tiêu đề")
    @Size(max = 200)
    private String tieuDe;

    @NotBlank(message = "Vui lòng nhập nội dung")
    @Size(max = 1500)
    private String noiDung;

    @NotNull
    private NotificationType loai = NotificationType.SYSTEM;

    private String doiTuong = "ALL";

    private String email;
}
