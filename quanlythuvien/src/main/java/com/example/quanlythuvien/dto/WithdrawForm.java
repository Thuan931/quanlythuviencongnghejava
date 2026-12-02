package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class WithdrawForm {

    @NotNull(message = "Vui lòng nhập số tiền cần rút")
    @DecimalMin(value = "50000", message = "Số tiền rút tối thiểu 50.000 ₫")
    @DecimalMax(value = "100000000", message = "Số tiền rút tối đa 100.000.000 ₫")
    private BigDecimal soTien;

    @NotBlank(message = "Vui lòng nhập tên ngân hàng")
    @Size(max = 120)
    private String tenNganHang;

    @NotBlank(message = "Vui lòng nhập số tài khoản")
    @Size(max = 60)
    private String soTaiKhoan;

    @NotBlank(message = "Vui lòng nhập tên chủ tài khoản")
    @Size(max = 160)
    private String chuTaiKhoan;

    @Size(max = 500)
    private String ghiChu;
}
