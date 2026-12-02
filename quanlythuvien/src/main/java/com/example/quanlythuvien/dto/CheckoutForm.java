package com.example.quanlythuvien.dto;

import com.example.quanlythuvien.enums.OrderType;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.enums.ShippingMethod;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutForm {

    @NotBlank(message = "Vui lòng nhập tên người nhận")
    @Size(max = 120)
    private String nguoiNhan;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String soDienThoai;

    @NotBlank(message = "Vui lòng nhập địa chỉ giao sách")
    @Size(max = 500)
    private String diaChiGiao;

    @Size(max = 500)
    private String ghiChu;

    @Min(value = 1, message = "Thời hạn thuê tối thiểu 1 ngày")
    private int soNgayThue = 14;

    @NotNull(message = "Vui lòng chọn hình thức giao hàng")
    private ShippingMethod phuongThucVanChuyen = ShippingMethod.STANDARD;

    @NotNull(message = "Vui lòng chọn phương thức thanh toán")
    private PaymentMethod phuongThucThanhToan = PaymentMethod.WALLET;

    private boolean thanhToanKhiNhanHang = false;

    private OrderType loaiDon = OrderType.RENTAL;
}
