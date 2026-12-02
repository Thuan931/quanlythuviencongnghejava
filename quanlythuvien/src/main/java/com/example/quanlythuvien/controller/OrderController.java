package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.ReturnRequestForm;
import com.example.quanlythuvien.entity.RentalOrder;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.PricingService;
import com.example.quanlythuvien.service.QrService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import com.example.quanlythuvien.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;
    private final PricingService pricingService;
    private final QrService qrService;
    private final SettingService settingService;

    @GetMapping("/don-thue")
    public String list(Authentication authentication,
                       @RequestParam(required = false) OrderStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       Model model) {
        User user = userService.requireUser(authentication);
        Page<RentalOrder> orders = orderService.listForUser(user, status,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(30, size))));
        model.addAttribute("orders", orders);
        model.addAttribute("status", status);
        model.addAttribute("statuses", OrderStatus.values());
        return "orders/list";
    }

    @GetMapping("/don-thue/{id}")
    public String detail(Authentication authentication, @PathVariable Long id, Model model) {
        User user = userService.requireUser(authentication);
        RentalOrder order = orderService.getOrderForUser(id, user);
        ReturnRequestForm returnForm = new ReturnRequestForm();
        returnForm.setDiaChiTra(order.getDiaChiGiao());

        model.addAttribute("order", order);
        model.addAttribute("returnForm", returnForm);
        model.addAttribute("canCancel", order.isCoTheHuy());
        model.addAttribute("canRequestReturn", order.getTrangThai() == OrderStatus.DELIVERED);
        model.addAttribute("canExtend", order.getTrangThai() == OrderStatus.DELIVERED
                && order.getSoNgayThue() < pricingService.getMaxRentalDays());
        model.addAttribute("maxDays", pricingService.getMaxRentalDays());
        model.addAttribute("hasPendingPenalty",
                !order.isDaThanhToanPhat() && order.getPhiPhatConNo().compareTo(BigDecimal.ZERO) > 0);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "orders/detail";
    }

    @PostMapping("/don-thue/{id}/yeu-cau-tra")
    public String requestReturn(Authentication authentication,
                                @PathVariable Long id,
                                @Valid @ModelAttribute("returnForm") ReturnRequestForm form,
                                BindingResult result,
                                RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error",
                    result.getFieldError() != null ? result.getFieldError().getDefaultMessage() : "Vui lòng nhập địa chỉ thu hồi.");
            return "redirect:/don-thue/" + id;
        }
        try {
            orderService.requestReturn(id, user, form.getDiaChiTra(), form.getGhiChu());
            redirectAttributes.addFlashAttribute("success",
                    "Đã gửi yêu cầu thu hồi sách tại nhà. Nhân viên BookNest sẽ sớm liên hệ với bạn.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/don-thue/" + id;
    }

    @PostMapping("/don-thue/{id}/gia-han")
    public String extendRental(Authentication authentication,
                               @PathVariable Long id,
                               @RequestParam(defaultValue = "7") int soNgayThem,
                               RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        try {
            orderService.extendRental(id, user, soNgayThem);
            redirectAttributes.addFlashAttribute("success", "Đã gia hạn thời gian thuê thành công.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/don-thue/" + id;
    }

    @PostMapping("/don-thue/{id}/huy")
    public String cancel(Authentication authentication,
                         @PathVariable Long id,
                         @RequestParam(required = false) String lyDo,
                         RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        try {
            orderService.getOrderForUser(id, user);
            orderService.cancel(id, user, lyDo);
            redirectAttributes.addFlashAttribute("success", "Đã hủy đơn thuê và hoàn tiền (nếu có) về ví BookNest.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/don-thue/" + id;
    }

    @PostMapping("/don-thue/{id}/thanh-toan-phat")
    public String payPenalty(Authentication authentication,
                             @PathVariable Long id,
                             @RequestParam(defaultValue = "WALLET") PaymentMethod phuongThuc,
                             RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        RentalOrder order = orderService.getOrderForUser(id, user);
        if (order.isDaThanhToanPhat() || order.getPhiPhatConNo().compareTo(BigDecimal.ZERO) <= 0) {
            redirectAttributes.addFlashAttribute("success", "Đơn hàng không còn khoản phạt nào cần thanh toán.");
            return "redirect:/don-thue/" + id;
        }
        if (phuongThuc == PaymentMethod.WALLET) {
            orderService.payRemainingPenalty(id, user, PaymentMethod.WALLET, "Ví BookNest");
            redirectAttributes.addFlashAttribute("success", "Đã thanh toán phí phạt bằng ví BookNest.");
            return "redirect:/don-thue/" + id;
        }
        if (phuongThuc == PaymentMethod.VNPAY) {
            return "redirect:/vnpay/pay?type=PENALTY&id=" + id;
        }
        return "redirect:/don-thue/" + id + "/thanh-toan-phat/qr";
    }

    @GetMapping("/don-thue/{id}/thanh-toan-phat/qr")
    public String penaltyQr(Authentication authentication, @PathVariable Long id, Model model) {
        User user = userService.requireUser(authentication);
        RentalOrder order = orderService.getOrderForUser(id, user);
        if (order.isDaThanhToanPhat() || order.getPhiPhatConNo().compareTo(BigDecimal.ZERO) <= 0) {
            return "redirect:/don-thue/" + id;
        }
        String content = "PHAT " + order.getMaDon();
        model.addAttribute("order", order);
        model.addAttribute("bank", qrService.getBankInfo());
        model.addAttribute("amount", order.getPhiPhatConNo());
        model.addAttribute("content", content);
        model.addAttribute("qrUrl", "/qr/phat/" + id + ".png");
        model.addAttribute("quickLinkUrl", qrService.vietQrQuickLink(order.getPhiPhatConNo().longValue(), content));
        model.addAttribute("demoMode", settingService.getBoolean(SettingsKeys.DEMO_MODE, true));
        return "orders/penalty-qr";
    }

    @GetMapping(value = "/qr/phat/{id}.png", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> penaltyQrImage(@PathVariable Long id) {
        RentalOrder order = orderService.getOrder(id);
        byte[] png = qrService.generatePng(order.getPhiPhatConNo().longValue(), "PHAT " + order.getMaDon());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noCache())
                .body(png);
    }

    @PostMapping("/don-thue/{id}/thanh-toan-phat/gia-lap")
    public String simulatePenaltyPayment(Authentication authentication,
                                         @PathVariable Long id,
                                         RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (!settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            redirectAttributes.addFlashAttribute("error", "Chế độ mô phỏng đang tắt.");
            return "redirect:/don-thue/" + id;
        }
        orderService.getOrderForUser(id, user);
        orderService.payRemainingPenalty(id, user, PaymentMethod.BANK_TRANSFER, "Mô phỏng thanh toán VietQR");
        redirectAttributes.addFlashAttribute("success", "Đã mô phỏng thanh toán phí phạt thành công.");
        return "redirect:/don-thue/" + id;
    }
}
