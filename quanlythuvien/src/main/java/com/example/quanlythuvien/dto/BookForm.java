package com.example.quanlythuvien.dto;

import com.example.quanlythuvien.enums.BookStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

@Getter
@Setter
public class BookForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập mã sách")
    @Size(max = 30, message = "Mã sách tối đa 30 ký tự")
    private String maSach;

    @NotBlank(message = "Vui lòng nhập tên sách")
    @Size(max = 300, message = "Tên sách tối đa 300 ký tự")
    private String tenSach;

    @Size(max = 200)
    private String tacGia;

    @Size(max = 200)
    private String nhaXuatBan;

    @Min(value = 1900, message = "Năm xuất bản không hợp lệ")
    @Max(value = 2100, message = "Năm xuất bản không hợp lệ")
    private Integer namXuatBan;

    @NotNull(message = "Vui lòng chọn thể loại")
    private Long theLoaiId;

    @Min(value = 0, message = "Số lượng không được âm")
    private int soLuongTong;

    @Min(value = 0, message = "Số lượng còn không được âm")
    private int soLuongCon;

    @NotNull(message = "Vui lòng nhập giá bìa")
    @DecimalMin(value = "0", message = "Giá bìa không được âm")
    private BigDecimal giaBia;

    @DecimalMin(value = "0", message = "Giá ebook không được âm")
    private BigDecimal giaBanEbook;

    @Size(max = 500)
    private String hinhAnh;

    private String moTa;

    private Integer soTrang;

    private boolean coEbook;

    private boolean choThue = true;

    private BookStatus trangThai = BookStatus.ACTIVE;

    private MultipartFile hinhAnhFile;

    private MultipartFile ebookFile;
}
