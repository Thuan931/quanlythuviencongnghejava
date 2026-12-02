package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.EbookOrder;
import com.example.quanlythuvien.entity.RentalOrder;
import com.example.quanlythuvien.entity.TopUp;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.EbookOrderStatus;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.enums.PaymentStatus;
import com.example.quanlythuvien.enums.TopUpStatus;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.EbookService;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import com.example.quanlythuvien.service.TopUpService;
import com.example.quanlythuvien.service.UserService;
import com.example.quanlythuvien.service.VnPayService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/vnpay")
@RequiredArgsConstructor
public class VnPayController {

    private final VnPayService vnPayService;
    private final OrderService orderService;
    private final EbookService ebookService;
    private final TopUpService topUpService;
    private final UserService userService;
    private final SettingService settingService;

    @GetMapping("/pay")
    public String startPayment(Authentication authentication,
                               @RequestParam String type,
                               @RequestParam Long id,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        String cleanType = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        PaymentMeta meta = resolvePaymentMeta(cleanType, id, user);

        if (vnPayService.isRealSandboxConfigured()) {
            String txnRef = cleanType + "_" + id + "_" + System.currentTimeMillis();
            String url = vnPayService.createPaymentUrl(request, txnRef, meta.amount(), meta.orderInfo());
            return "redirect:" + url;
        }
        if (settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            return "redirect:/vnpay/demo-pay?type=" + cleanType + "&id=" + id;
        }
        redirectAttributes.addFlashAttribute("error", "Cổng VNPay Sandbox chưa được cấu hình và chế độ demo đang tắt.");
        return "redirect:" + meta.fallbackUrl();
    }

    @GetMapping("/demo-pay")
    public String demoPayPage(Authentication authentication,
                              @RequestParam String type,
                              @RequestParam Long id,
                              Model model) {
        User user = userService.requireUser(authentication);
        String cleanType = type.trim().toUpperCase(Locale.ROOT);
        PaymentMeta meta = resolvePaymentMeta(cleanType, id, user);
        model.addAttribute("type", cleanType);
        model.addAttribute("targetId", id);
        model.addAttribute("code", meta.code());
        model.addAttribute("amount", meta.amount());
        model.addAttribute("orderInfo", meta.orderInfo());
        model.addAttribute("cancelUrl", meta.fallbackUrl());
        model.addAttribute("testCardNumber", "9704198526191432198");
        model.addAttribute("testCardHolder", "NGUYEN VAN A");
        model.addAttribute("testExpiry", "07/15");
        model.addAttribute("testOtp", "123456");
        return "payment/vnpay-sandbox";
    }

    @PostMapping("/demo-submit")
    public String demoSubmit(Authentication authentication,
                             @RequestParam String type,
                             @RequestParam Long id,
                             @RequestParam(defaultValue = "SUCCESS") String outcome,
                             @RequestParam(required = false) String cardNumber,
                             @RequestParam(required = false) String otp,
                             RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        String cleanType = type.trim().toUpperCase(Locale.ROOT);
        PaymentMeta meta = resolvePaymentMeta(cleanType, id, user);

        if (!settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            redirectAttributes.addFlashAttribute("error", "Chế độ mô phỏng đang tắt.");
            return "redirect:" + meta.fallbackUrl();
        }
        if (!"SUCCESS".equalsIgnoreCase(outcome)) {
            redirectAttributes.addFlashAttribute("error", "Giao dịch VNPay Sandbox đã bị hủy.");
            return "redirect:" + meta.fallbackUrl();
        }
        String redirect = completeTransaction(cleanType, id, "Mô phỏng VNPay Sandbox (Thẻ "
                + (cardNumber == null || cardNumber.isBlank() ? "970419***198" : cardNumber.trim()) + ")");
        redirectAttributes.addFlashAttribute("success", "Thanh toán qua VNPay Sandbox thành công cho " + meta.code() + "!");
        return "redirect:" + redirect;
    }

    @GetMapping("/return")
    public String vnPayReturn(@RequestParam Map<String, String> params, RedirectAttributes redirectAttributes) {
        if (!vnPayService.verifySignature(params)) {
            redirectAttributes.addFlashAttribute("error", "Chữ ký phản hồi từ VNPay không hợp lệ.");
            return "redirect:/";
        }
        String responseCode = params.getOrDefault("vnp_ResponseCode", "");
        String txnRef = params.getOrDefault("vnp_TxnRef", "");
        String[] parts = txnRef.split("_");
        if (parts.length < 2) {
            redirectAttributes.addFlashAttribute("error", "Mã tham chiếu giao dịch VNPay không hợp lệ.");
            return "redirect:/";
        }
        String type = parts[0];
        Long id = Long.parseLong(parts[1]);
        if (!"00".equals(responseCode)) {
            redirectAttributes.addFlashAttribute("error",
                    "Thanh toán VNPay chưa thành công (Mã phản hồi: " + responseCode + ").");
            return "redirect:" + fallbackRedirect(type, id);
        }
        String redirect = completeTransaction(type, id, "VNPay Sandbox #" + params.getOrDefault("vnp_TransactionNo", txnRef));
        redirectAttributes.addFlashAttribute("success", "Thanh toán VNPay Sandbox thành công!");
        return "redirect:" + redirect;
    }

    @RequestMapping("/ipn")
    @ResponseBody
    public Map<String, String> vnPayIpn(@RequestParam Map<String, String> params) {
        Map<String, String> resp = new LinkedHashMap<>();
        try {
            if (!vnPayService.verifySignature(params)) {
                resp.put("RspCode", "97");
                resp.put("Message", "Invalid Signature");
                return resp;
            }
            String txnRef = params.getOrDefault("vnp_TxnRef", "");
            String[] parts = txnRef.split("_");
            if (parts.length < 2) {
                resp.put("RspCode", "01");
                resp.put("Message", "Order not Found");
                return resp;
            }
            String type = parts[0];
            Long id = Long.parseLong(parts[1]);
            if ("00".equals(params.get("vnp_ResponseCode"))) {
                completeTransaction(type, id, "VNPay IPN #" + params.getOrDefault("vnp_TransactionNo", txnRef));
            }
            resp.put("RspCode", "00");
            resp.put("Message", "Confirm Success");
        } catch (Exception ex) {
            resp.put("RspCode", "99");
            resp.put("Message", ex.getMessage());
        }
        return resp;
    }

    private PaymentMeta resolvePaymentMeta(String type, Long id, User user) {
        return switch (type) {
            case "RENTAL" -> {
                RentalOrder order = orderService.getOrderForUser(id, user);
                if (order.getTrangThaiThanhToan() == PaymentStatus.PAID) {
                    throw new BusinessException("Đơn thuê này đã được thanh toán.");
                }
                yield new PaymentMeta(order.getMaDon(), order.getTongThanhToan(),
                        "Thanh toan don thue sach " + order.getMaDon(), "/don-thue/" + id);
            }
            case "EBOOK" -> {
                EbookOrder order = ebookService.getOrderForUser(id, user);
                if (order.getTrangThai() == EbookOrderStatus.PAID) {
                    throw new BusinessException("Đơn sách điện tử này đã được thanh toán.");
                }
                yield new PaymentMeta(order.getMaDon(), order.getGia(),
                        "Mua sach dien tu " + order.getMaDon(), "/ebook/thanh-toan/" + id);
            }
            case "TOPUP" -> {
                TopUp topUp = topUpService.getForUser(id, user);
                if (topUp.getTrangThai() == TopUpStatus.CONFIRMED) {
                    throw new BusinessException("Lệnh nạp tiền này đã được xác nhận.");
                }
                yield new PaymentMeta(topUp.getMaGiaoDich(), topUp.getSoTien(),
                        "Nap vi BookNest " + topUp.getMaGiaoDich(), "/vi/nap-tien/" + id);
            }
            case "PENALTY" -> {
                RentalOrder order = orderService.getOrderForUser(id, user);
                if (order.isDaThanhToanPhat() || order.getPhiPhatConNo().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessException("Đơn này không còn khoản phạt nào cần thanh toán.");
                }
                yield new PaymentMeta(order.getMaDon(), order.getPhiPhatConNo(),
                        "Thanh toan phi phat don " + order.getMaDon(), "/don-thue/" + id);
            }
            default -> throw new BusinessException("Loại thanh toán VNPay không hợp lệ.");
        };
    }

    private String completeTransaction(String type, Long id, String actor) {
        return switch (type) {
            case "RENTAL" -> {
                orderService.markPaid(id, actor);
                yield "/don-thue/" + id;
            }
            case "EBOOK" -> {
                EbookOrder order = ebookService.markPaid(id, actor);
                yield "/ebook/doc/" + order.getSach().getId();
            }
            case "TOPUP" -> {
                TopUp topUp = topUpService.get(id);
                topUpService.confirm(id, topUp.getNguoiDung());
                yield "/vi";
            }
            case "PENALTY" -> {
                RentalOrder order = orderService.getOrder(id);
                orderService.payRemainingPenalty(id, order.getNguoiDung(), PaymentMethod.VNPAY, actor);
                yield "/don-thue/" + id;
            }
            default -> "/";
        };
    }

    private String fallbackRedirect(String type, Long id) {
        return switch (type) {
            case "RENTAL", "PENALTY" -> "/don-thue/" + id;
            case "EBOOK" -> "/ebook/thanh-toan/" + id;
            case "TOPUP" -> "/vi/nap-tien/" + id;
            default -> "/";
        };
    }

    private record PaymentMeta(String code, BigDecimal amount, String orderInfo, String fallbackUrl) {
    }
}
