package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.CartTotals;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.ShippingMethod;
import com.example.quanlythuvien.service.CartService;
import com.example.quanlythuvien.service.PricingService;
import com.example.quanlythuvien.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final UserService userService;
    private final PricingService pricingService;

    @GetMapping("/gio-hang")
    public String cart(Authentication authentication,
                       @RequestParam(defaultValue = "14") int days,
                       @RequestParam(defaultValue = "STANDARD") String shipping,
                       @RequestParam(defaultValue = "false") boolean cod,
                       Model model) {
        User user = userService.requireUser(authentication);
        int maxDays = pricingService.getMaxRentalDays();
        int safeDays = Math.max(1, Math.min(maxDays, days));
        ShippingMethod method = parseShipping(shipping);
        CartTotals totals = cartService.getTotals(user, safeDays, method, cod);
        model.addAttribute("totals", totals);
        model.addAttribute("days", safeDays);
        model.addAttribute("maxDays", maxDays);
        model.addAttribute("cod", cod);
        model.addAttribute("shippingMethod", method);
        model.addAttribute("shippingMethods", ShippingMethod.values());
        return "cart";
    }

    @PostMapping("/gio-hang/them")
    public String add(Authentication authentication,
                      @RequestParam Long bookId,
                      @RequestParam(defaultValue = "1") int soLuong,
                      HttpServletRequest request,
                      RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        try {
            cartService.add(user, bookId, soLuong);
            redirectAttributes.addFlashAttribute("success", "Đã thêm sách vào giỏ hàng.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:" + safeReferer(request);
    }

    @PostMapping("/gio-hang/cap-nhat")
    public String update(Authentication authentication,
                         @RequestParam Long itemId,
                         @RequestParam int soLuong,
                         RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        try {
            cartService.update(user, itemId, soLuong);
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật giỏ hàng.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/gio-hang";
    }

    @PostMapping("/gio-hang/xoa")
    public String remove(Authentication authentication,
                         @RequestParam Long itemId,
                         RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        try {
            cartService.remove(user, itemId);
            redirectAttributes.addFlashAttribute("success", "Đã xóa sách khỏi giỏ hàng.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/gio-hang";
    }

    @PostMapping("/gio-hang/xoa-tat-ca")
    public String clear(Authentication authentication, RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        cartService.clear(user);
        redirectAttributes.addFlashAttribute("success", "Đã xóa toàn bộ giỏ hàng.");
        return "redirect:/gio-hang";
    }

    @GetMapping("/gio-hang/totals")
    @ResponseBody
    public Map<String, Object> totals(Authentication authentication,
                                      @RequestParam(defaultValue = "14") int days,
                                      @RequestParam(defaultValue = "STANDARD") String shipping,
                                      @RequestParam(defaultValue = "false") boolean cod) {
        User user = userService.requireUser(authentication);
        int safeDays = Math.max(1, Math.min(pricingService.getMaxRentalDays(), days));
        CartTotals totals = cartService.getTotals(user, safeDays, parseShipping(shipping), cod);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rentalFee", totals.rentalFee());
        result.put("deposit", totals.deposit());
        result.put("shippingFee", totals.shippingFee());
        result.put("total", totals.total());
        result.put("walletAvailable", totals.walletAvailable());
        result.put("duSoDu", totals.duSoDu());
        result.put("itemCount", totals.items().size());
        return result;
    }

    private ShippingMethod parseShipping(String value) {
        try {
            return ShippingMethod.valueOf(value == null ? "STANDARD" : value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return ShippingMethod.STANDARD;
        }
    }

    private String safeReferer(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null || referer.isBlank() || referer.contains("/gio-hang/them")) {
            return "/gio-hang";
        }
        return referer;
    }
}
