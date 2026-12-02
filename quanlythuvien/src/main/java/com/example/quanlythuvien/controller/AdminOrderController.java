package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.RentalOrder;
import com.example.quanlythuvien.entity.RentalOrderItem;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.ItemCondition;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.PaymentStatus;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.PricingService;
import com.example.quanlythuvien.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/don-thue")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;
    private final UserService userService;
    private final PricingService pricingService;

    @GetMapping
    public String list(@RequestParam(required = false) String kw,
                       @RequestParam(required = false) OrderStatus status,
                       @RequestParam(required = false) PaymentStatus paymentStatus,
                       @RequestParam(defaultValue = "moi-nhat") String sort,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "12") int size,
                       Model model) {
        Sort sortSpec = "gia-tri".equals(sort)
                ? Sort.by(Sort.Direction.DESC, "tongThanhToan")
                : Sort.by(Sort.Direction.DESC, "ngayTao");
        Page<RentalOrder> orders = orderService.listAdmin(kw, status, paymentStatus,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(50, size)), sortSpec));
        model.addAttribute("orders", orders);
        model.addAttribute("kw", kw);
        model.addAttribute("status", status);
        model.addAttribute("paymentStatus", paymentStatus);
        model.addAttribute("sort", sort);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("paymentStatuses", PaymentStatus.values());
        model.addAttribute("statusSummary", orderService.statusSummary());
        return "admin/orders/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        RentalOrder order = orderService.getOrder(id);
        model.addAttribute("order", order);
        model.addAttribute("conditions", ItemCondition.values());
        model.addAttribute("lateFeePerDay", pricingService.getLateFeePerDay());
        model.addAttribute("estimatedLateFee", pricingService.calcLateFee(order.getSoNgayTre()));
        return "admin/orders/detail";
    }

    @GetMapping("/{id}/in")
    public String printInvoice(@PathVariable Long id, Model model) {
        model.addAttribute("order", orderService.getOrder(id));
        model.addAttribute("printedAt", java.time.LocalDateTime.now());
        return "admin/orders/print";
    }

    @PostMapping("/{id}/xac-nhan-thanh-toan")
    public String markPaid(Authentication authentication, @PathVariable Long id,
                           RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.markPaid(id, "Xác nhận bởi " + staff.getHoTen());
            redirectAttributes.addFlashAttribute("success", "Đã xác nhận thanh toán cho đơn thuê.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/xac-nhan")
    public String confirm(Authentication authentication, @PathVariable Long id,
                          RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.confirm(id, staff);
            redirectAttributes.addFlashAttribute("success", "Đã xác nhận đơn thuê.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/dong-goi")
    public String pack(Authentication authentication, @PathVariable Long id,
                       RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.pack(id, staff);
            redirectAttributes.addFlashAttribute("success", "Đã chuyển đơn sang trạng thái Đang đóng gói.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/giao-hang")
    public String ship(Authentication authentication, @PathVariable Long id,
                       @RequestParam(required = false) String maVanDon,
                       RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.ship(id, staff, maVanDon);
            redirectAttributes.addFlashAttribute("success", "Đã giao đơn cho đơn vị vận chuyển.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/da-giao")
    public String deliver(Authentication authentication, @PathVariable Long id,
                          RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.deliver(id, staff);
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật đơn sang Đang thuê (đã giao tới khách).");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/thu-cod")
    public String markCod(Authentication authentication, @PathVariable Long id,
                          RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.markCodCollected(id, staff);
            redirectAttributes.addFlashAttribute("success", "Đã ghi nhận thu phí vận chuyển COD.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/bat-dau-thu-hoi")
    public String startReturn(Authentication authentication, @PathVariable Long id,
                              @RequestParam(required = false) String maVanDonTra,
                              RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.startReturn(id, staff, maVanDonTra);
            redirectAttributes.addFlashAttribute("success", "Đã chuyển đơn sang trạng thái Đang thu hồi sách.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/hoan-tat-tra")
    public String completeReturn(Authentication authentication,
                                 @PathVariable Long id,
                                 @RequestParam Map<String, String> allParams,
                                 @RequestParam(required = false) String ghiChu,
                                 RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            RentalOrder order = orderService.getOrder(id);
            Map<Long, ItemCondition> conditions = new LinkedHashMap<>();
            Map<Long, BigDecimal> penalties = new LinkedHashMap<>();
            for (RentalOrderItem item : order.getChiTiet()) {
                String condStr = firstNonBlank(
                        allParams.get("condition_" + item.getId()),
                        allParams.get("tinhTrang_" + item.getId()));
                if (condStr != null) {
                    try {
                        conditions.put(item.getId(), ItemCondition.valueOf(condStr.trim().toUpperCase()));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                String penStr = firstNonBlank(
                        allParams.get("penalty_" + item.getId()),
                        allParams.get("phiPhat_" + item.getId()));
                if (penStr != null) {
                    try {
                        penalties.put(item.getId(), new BigDecimal(penStr.trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            orderService.completeReturn(id, staff, conditions, penalties, ghiChu);
            redirectAttributes.addFlashAttribute("success",
                    "Đã hoàn tất thu hồi sách, tính phí phạt/hoàn cọc và cập nhật tồn kho.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    @PostMapping("/{id}/huy")
    public String cancel(Authentication authentication, @PathVariable Long id,
                         @RequestParam(required = false) String lyDo,
                         RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            orderService.cancel(id, staff, lyDo);
            redirectAttributes.addFlashAttribute("success", "Đã hủy đơn thuê.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/don-thue/" + id;
    }

    private String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return b != null && !b.isBlank() ? b : null;
    }
}
