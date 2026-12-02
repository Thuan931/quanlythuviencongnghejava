package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class TopUpForm {

    @NotNull(message = "Vui lòng nhập số tiền cần nạp")
    @DecimalMin(value = "10000", message = "Số tiền nạp tối thiểu 10.000 ₫")
    @DecimalMax(value = "100000000", message = "Số tiền nạp tối đa 100.000.000 ₫")
    private BigDecimal soTien;
}
