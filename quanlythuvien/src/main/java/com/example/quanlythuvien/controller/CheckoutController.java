package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.BankInfo;
import com.example.quanlythuvien.dto.CartTotals;
import com.example.quanlythuvien.dto.CheckoutForm;
import com.example.quanlythuvien.entity.RentalOrder;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.OrderType;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.enums.ShippingMethod;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.CartService;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.PricingService;
import com.example.quanlythuvien.service.QrService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import com.example.quanlythuvien.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequiredArgsConstructor
public class CheckoutController {

    private final CartService cartService;
    private final OrderService orderService;
    private final UserService userService;
    private final PricingService pricingService;
    private final QrService qrService;
    private final SettingService settingService;

    @GetMapping("/thanh-toan")
    public String checkout(Authentication authentication,
                           @RequestParam(defaultValue = "14") int days,
                           @RequestParam(defaultValue = "STANDARD") String shipping,
                           @RequestParam(defaultValue = "false") boolean cod,
                           Model model) {
        User user = userService.requireUser(authentication);
        CartTotals totals = cartService.getTotals(user, days, parseShipping(shipping), cod);
        if (totals.items().isEmpty()) {
            return "redirect:/gio-hang";
        }
        CheckoutForm form = cartService.createCheckoutForm(user, days, parseShipping(shipping));
        form.setThanhToanKhiNhanHang(cod);
        populate(model, user, form, totals, days, parseShipping(shipping));
        return "checkout";
    }

    @GetMapping("/mua-sach")
    public String purchaseCheckout(Authentication authentication,
                                   @RequestParam(defaultValue = "STANDARD") String shipping,
                                   @RequestParam(defaultValue = "false") boolean cod,
                                   Model model) {
        User user = userService.requireUser(authentication);
        CartTotals totals = cartService.getPurchaseTotals(user, parseShipping(shipping), cod);
        if (totals.items().isEmpty()) {
            return "redirect:/gio-hang";
        }
        CheckoutForm form = cartService.createCheckoutForm(user, 0, parseShipping(shipping));
        form.setThanhToanKhiNhanHang(cod);
        form.setLoaiDon(OrderType.PURCHASE);
        form.setSoNgayThue(0);
        populate(model, user, form, totals, 0, parseShipping(shipping));
        model.addAttribute("isPurchase", true);
        return "checkout";
    }

    @PostMapping("/thanh-toan")
    public String placeOrder(Authentication authentication,
                             @Valid @ModelAttribute("form") CheckoutForm form,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        int days = Math.max(1, Math.min(form.getSoNgayThue(), pricingService.getMaxRentalDays()));
        CartTotals totals = cartService.getTotals(user, days, form.getPhuongThucVanChuyen(), form.isThanhToanKhiNhanHang());
        if (result.hasErrors()) {
            populate(model, user, form, totals, days, form.getPhuongThucVanChuyen());
            return "checkout";
        }
        try {
            RentalOrder order = orderService.createOrder(user, form);
            if (order.getTrangThai() == OrderStatus.PENDING_PAYMENT) {
                if (order.getPhuongThucThanhToan() == PaymentMethod.VNPAY) {
                    return "redirect:/vnpay/pay?type=RENTAL&id=" + order.getId();
                }
                return "redirect:/thanh-toan/qr/" + order.getId();
            }
            redirectAttributes.addFlashAttribute("success", "Đặt đơn thuê thành công! BookNest sẽ sớm liên hệ giao sách.");
            return "redirect:/don-thue/" + order.getId();
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            populate(model, user, form, totals, days, form.getPhuongThucVanChuyen());
            return "checkout";
        }
    }

    @GetMapping("/thanh-toan/qr/{id}")
    public String qr(Authentication authentication, @PathVariable Long id, Model model) {
        User user = userService.requireUser(authentication);
        RentalOrder order = orderService.getOrderForUser(id, user);
        if (order.getTrangThaiThanhToan() == com.example.quanlythuvien.enums.PaymentStatus.PAID) {
            return "redirect:/don-thue/" + id;
        }
        BankInfo bank = qrService.getBankInfo();
        model.addAttribute("order", order);
        model.addAttribute("bank", bank);
        model.addAttribute("amount", order.getTongThanhToan());
        model.addAttribute("content", order.getMaDon());
        model.addAttribute("qrUrl", "/qr/don-thue/" + id + ".png");
        model.addAttribute("quickLinkUrl", qrService.vietQrQuickLink(order.getTongThanhToan().longValue(), order.getMaDon()));
        model.addAttribute("demoMode", settingService.getBoolean(SettingsKeys.DEMO_MODE, true));
        return "payment-qr";
    }

    @GetMapping(value = "/qr/don-thue/{id}.png", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> qrImage(@PathVariable Long id) {
        RentalOrder order = orderService.getOrder(id);
        byte[] png = qrService.generatePng(order.getTongThanhToan().longValue(), order.getMaDon());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noCache())
                .body(png);
    }

    @PostMapping("/thanh-toan/xac-nhan/{id}")
    public String customerReported(Authentication authentication, @PathVariable Long id,
                                   RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        orderService.customerReported(id, user);
        redirectAttributes.addFlashAttribute("success",
                "Đã ghi nhận thông báo chuyển khoản. Nhân viên sẽ kiểm tra và xác nhận trong ít phút.");
        return "redirect:/don-thue/" + id;
    }

    @PostMapping("/thanh-toan/gia-lap/{id}")
    public String simulatePayment(Authentication authentication, @PathVariable Long id,
                                  RedirectAttributes redirectAttributes) {
        userService.requireUser(authentication);
        if (!settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            redirectAttributes.addFlashAttribute("error", "Chế độ mô phỏng thanh toán đang tắt.");
            return "redirect:/don-thue/" + id;
        }
        RentalOrder order = orderService.markPaid(id, "Mô phỏng thanh toán VietQR");
        redirectAttributes.addFlashAttribute("success", "Đã mô phỏng thanh toán thành công cho đơn " + order.getMaDon() + ".");
        return "redirect:/don-thue/" + id;
    }

    @PostMapping("/thanh-toan/huy/{id}")
    public String cancel(Authentication authentication, @PathVariable Long id,
                         @RequestParam(required = false) String lyDo,
                         RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        orderService.cancel(id, user, lyDo == null || lyDo.isBlank() ? "Khách hủy đơn" : lyDo);
        redirectAttributes.addFlashAttribute("success", "Đã hủy đơn thuê.");
        return "redirect:/don-thue";
    }

    private void populate(Model model, User user, CheckoutForm form, CartTotals totals,
                          int days, ShippingMethod shipping) {
        model.addAttribute("form", form);
        model.addAttribute("totals", totals);
        model.addAttribute("days", Math.max(1, Math.min(days, pricingService.getMaxRentalDays())));
        model.addAttribute("shippingMethod", shipping);
        model.addAttribute("shippingMethods", ShippingMethod.values());
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("walletAvailable", totals.walletAvailable());
        model.addAttribute("maxDays", pricingService.getMaxRentalDays());
        model.addAttribute("demoMode", settingService.getBoolean(SettingsKeys.DEMO_MODE, true));
        model.addAttribute("bank", qrService.getBankInfo());
        model.addAttribute("policySummary", pricingService.getRentalPolicySummary());
    }

    private ShippingMethod parseShipping(String value) {
        try {
            return ShippingMethod.valueOf(value == null ? "STANDARD" : value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return ShippingMethod.STANDARD;
        }
    }
}
