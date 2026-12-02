package com.example.quanlythuvien.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewForm {

    @Min(value = 1, message = "Vui lòng chọn số sao")
    @Max(value = 5, message = "Số sao tối đa là 5")
    private int soSao = 5;

    @Size(max = 1500, message = "Nội dung đánh giá tối đa 1.500 ký tự")
    private String noiDung;
}
