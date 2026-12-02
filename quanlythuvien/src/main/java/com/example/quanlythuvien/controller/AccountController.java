package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.ChangePasswordForm;
import com.example.quanlythuvien.dto.ProfileForm;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.EbookService;
import com.example.quanlythuvien.service.FavoriteService;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.UserService;
import com.example.quanlythuvien.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tai-khoan")
@RequiredArgsConstructor
public class AccountController {

    private final UserService userService;
    private final WalletService walletService;
    private final OrderService orderService;
    private final EbookService ebookService;
    private final FavoriteService favoriteService;

    @GetMapping
    public String profile(Authentication authentication, Model model) {
        User user = userService.requireUser(authentication);
        ProfileForm form = new ProfileForm();
        form.setHoTen(user.getHoTen());
        form.setSoDienThoai(user.getSoDienThoai());
        form.setDiaChi(user.getDiaChi());
        form.setTenNganHang(user.getTenNganHang());
        form.setSoTaiKhoan(user.getSoTaiKhoan());
        form.setChuTaiKhoan(user.getChuTaiKhoan());

        populateSummary(model, user, form, new ChangePasswordForm());
        return "account/profile";
    }

    @PostMapping("/cap-nhat")
    public String updateProfile(Authentication authentication,
                                @Valid @ModelAttribute("profileForm") ProfileForm form,
                                BindingResult result,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (result.hasErrors()) {
            populateSummary(model, user, form, new ChangePasswordForm());
            return "account/profile";
        }
        userService.updateProfile(user, form);
        redirectAttributes.addFlashAttribute("success", "Đã cập nhật thông tin tài khoản.");
        return "redirect:/tai-khoan";
    }

    @PostMapping("/doi-mat-khau")
    public String changePassword(Authentication authentication,
                                 @Valid @ModelAttribute("passwordForm") ChangePasswordForm form,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (result.hasErrors()) {
            ProfileForm profileForm = new ProfileForm();
            profileForm.setHoTen(user.getHoTen());
            profileForm.setSoDienThoai(user.getSoDienThoai());
            profileForm.setDiaChi(user.getDiaChi());
            profileForm.setTenNganHang(user.getTenNganHang());
            profileForm.setSoTaiKhoan(user.getSoTaiKhoan());
            profileForm.setChuTaiKhoan(user.getChuTaiKhoan());
            populateSummary(model, user, profileForm, form);
            return "account/profile";
        }
        try {
            userService.changePassword(user, form);
            redirectAttributes.addFlashAttribute("success", "Đổi mật khẩu thành công.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/tai-khoan";
    }

    private void populateSummary(Model model, User user, ProfileForm profileForm, ChangePasswordForm passwordForm) {
        model.addAttribute("user", user);
        model.addAttribute("profileForm", profileForm);
        model.addAttribute("passwordForm", passwordForm);
        model.addAttribute("walletAvailable", walletService.getAvailable(user));
        model.addAttribute("orderCount", orderService.countForUser(user));
        model.addAttribute("ebookCount", ebookService.myShelf(user).size());
        model.addAttribute("favoriteCount", favoriteService.list(user).size());
    }
}
