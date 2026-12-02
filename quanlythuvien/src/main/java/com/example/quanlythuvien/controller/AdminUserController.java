package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.NotificationForm;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.Wallet;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.NotificationService;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.ReviewService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.UserService;
import com.example.quanlythuvien.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;
    private final WalletService walletService;
    private final OrderService orderService;
    private final ReviewService reviewService;
    private final NotificationService notificationService;
    private final SettingService settingService;

    @GetMapping("/nguoi-dung")
    public String users(@RequestParam(required = false) String kw,
                        @RequestParam(required = false) Role role,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "15") int size,
                        Model model) {
        Page<User> users = userService.search(kw, role,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(50, size)),
                        Sort.by(Sort.Direction.DESC, "ngayTao")));
        model.addAttribute("users", users);
        model.addAttribute("kw", kw);
        model.addAttribute("role", role);
        model.addAttribute("roles", Role.values());
        return "admin/users/list";
    }

    @GetMapping("/nguoi-dung/{id}")
    public String userDetail(@PathVariable Long id, Model model) {
        User user = userService.findById(id);
        Wallet wallet = walletService.getByUser(user);
        model.addAttribute("user", user);
        model.addAttribute("wallet", wallet);
        model.addAttribute("heldDeposit", walletService.getHeldDeposit(user.getId()));
        model.addAttribute("availableBalance", walletService.getAvailable(wallet));
        model.addAttribute("transactions", walletService.history(user, PageRequest.of(0, 12)));
        model.addAttribute("orders", orderService.listForUser(user, null, PageRequest.of(0, 10)));
        model.addAttribute("roles", Role.values());
        return "admin/users/detail";
    }

    @PostMapping("/nguoi-dung/{id}/vai-tro")
    @PreAuthorize("hasRole('ADMIN')")
    public String updateRole(@PathVariable Long id,
                             @RequestParam Role vaiTro,
                             RedirectAttributes redirectAttributes) {
        userService.updateRole(id, vaiTro);
        redirectAttributes.addFlashAttribute("success", "Đã cập nhật vai trò người dùng thành " + vaiTro.getLabel() + ".");
        return "redirect:/admin/nguoi-dung/" + id;
    }

    @GetMapping("/danh-gia")
    public String reviews(@RequestParam(defaultValue = "false") boolean chiAn,
                          @RequestParam(defaultValue = "0") int page,
                          Model model) {
        model.addAttribute("reviews", reviewService.adminPage(chiAn, PageRequest.of(Math.max(0, page), 15)));
        model.addAttribute("chiAn", chiAn);
        return "admin/reviews";
    }

    @PostMapping("/danh-gia/{id}/hien-thi")
    public String toggleReview(@PathVariable Long id, Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        reviewService.toggleVisible(id, userService.requireUser(authentication));
        redirectAttributes.addFlashAttribute("success", "Đã cập nhật trạng thái hiển thị đánh giá.");
        return "redirect:/admin/danh-gia";
    }

    @PostMapping("/danh-gia/{id}/phan-hoi")
    public String replyReview(@PathVariable Long id,
                              @RequestParam String phanHoi,
                              RedirectAttributes redirectAttributes) {
        reviewService.reply(id, phanHoi);
        redirectAttributes.addFlashAttribute("success", "Đã gửi phản hồi đánh giá tới độc giả.");
        return "redirect:/admin/danh-gia";
    }

    @PostMapping("/danh-gia/{id}/xoa")
    public String deleteReview(@PathVariable Long id, Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        reviewService.delete(id, userService.requireUser(authentication));
        redirectAttributes.addFlashAttribute("success", "Đã xóa đánh giá.");
        return "redirect:/admin/danh-gia";
    }

    @GetMapping("/thong-bao")
    public String notificationPage(Model model) {
        model.addAttribute("form", new NotificationForm());
        model.addAttribute("types", NotificationType.values());
        return "admin/notifications";
    }

    @PostMapping("/thong-bao/gui")
    public String sendNotification(@Valid @ModelAttribute("form") NotificationForm form,
                                   BindingResult result,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("types", NotificationType.values());
            return "admin/notifications";
        }
        try {
            int count = notificationService.guiThongBao(form);
            redirectAttributes.addFlashAttribute("success",
                    "Đã gửi thông báo thời gian thực tới " + count + " tài khoản.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/thong-bao";
    }

    @GetMapping("/cau-hinh")
    @PreAuthorize("hasRole('ADMIN')")
    public String settings(Model model) {
        model.addAttribute("groupedSettings", settingService.getGrouped());
        return "admin/settings";
    }

    @PostMapping("/cau-hinh/luu")
    @PreAuthorize("hasRole('ADMIN')")
    public String saveSettings(@RequestParam Map<String, String> params, RedirectAttributes redirectAttributes) {
        Map<String, String> clean = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            if ("_csrf".equals(key)) {
                continue;
            }
            clean.put(key, entry.getValue());
        }
        settingService.updateAll(clean);
        settingService.reload();
        redirectAttributes.addFlashAttribute("success",
                "Đã lưu toàn bộ thông số cấu hình hệ thống (áp dụng ngay lập tức mà không cần sửa mã nguồn).");
        return "redirect:/admin/cau-hinh";
    }
}
