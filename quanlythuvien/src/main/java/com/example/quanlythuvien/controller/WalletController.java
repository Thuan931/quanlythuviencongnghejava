package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.TopUpForm;
import com.example.quanlythuvien.dto.WithdrawForm;
import com.example.quanlythuvien.entity.TopUp;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.Wallet;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.enums.TopUpStatus;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.QrService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import com.example.quanlythuvien.service.TopUpService;
import com.example.quanlythuvien.service.UserService;
import com.example.quanlythuvien.service.WalletService;
import com.example.quanlythuvien.service.WithdrawService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

@Controller
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final TopUpService topUpService;
    private final WithdrawService withdrawService;
    private final UserService userService;
    private final QrService qrService;
    private final SettingService settingService;

    @GetMapping("/vi")
    public String wallet(Authentication authentication,
                         @RequestParam(defaultValue = "0") int page,
                         Model model) {
        User user = userService.requireUser(authentication);
        WithdrawForm withdrawForm = new WithdrawForm();
        withdrawForm.setTenNganHang(user.getTenNganHang());
        withdrawForm.setSoTaiKhoan(user.getSoTaiKhoan());
        withdrawForm.setChuTaiKhoan(user.getChuTaiKhoan() == null || user.getChuTaiKhoan().isBlank()
                ? user.getHoTen().toUpperCase() : user.getChuTaiKhoan());

        populateWalletModel(model, user, page, new TopUpForm(), withdrawForm);
        return "wallet/index";
    }

    @PostMapping("/vi/nap-tien")
    public String createTopUp(Authentication authentication,
                              @Valid @ModelAttribute("topUpForm") TopUpForm form,
                              BindingResult result,
                              @RequestParam(defaultValue = "BANK_TRANSFER") PaymentMethod method,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (result.hasErrors()) {
            WithdrawForm withdrawForm = new WithdrawForm();
            withdrawForm.setTenNganHang(user.getTenNganHang());
            withdrawForm.setSoTaiKhoan(user.getSoTaiKhoan());
            withdrawForm.setChuTaiKhoan(user.getChuTaiKhoan());
            populateWalletModel(model, user, 0, form, withdrawForm);
            return "wallet/index";
        }
        try {
            TopUp topUp = topUpService.create(user, form.getSoTien());
            if (method == PaymentMethod.VNPAY) {
                return "redirect:/vnpay/pay?type=TOPUP&id=" + topUp.getId();
            }
            return "redirect:/vi/nap-tien/" + topUp.getId();
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/vi";
        }
    }

    @GetMapping("/vi/nap-tien/{id}")
    public String topUpQr(Authentication authentication, @PathVariable Long id, Model model) {
        User user = userService.requireUser(authentication);
        TopUp topUp = topUpService.getForUser(id, user);
        if (topUp.getTrangThai() == TopUpStatus.CONFIRMED) {
            return "redirect:/vi";
        }
        model.addAttribute("topUp", topUp);
        model.addAttribute("bank", qrService.getBankInfo());
        model.addAttribute("qrUrl", "/qr/nap-tien/" + id + ".png");
        model.addAttribute("quickLinkUrl", qrService.vietQrQuickLink(topUp.getSoTien().longValue(), topUp.getNoiDung()));
        model.addAttribute("demoMode", settingService.getBoolean(SettingsKeys.DEMO_MODE, true));
        return "wallet/topup-qr";
    }

    @GetMapping(value = "/qr/nap-tien/{id}.png", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> topUpQrImage(@PathVariable Long id) {
        TopUp topUp = topUpService.get(id);
        byte[] png = qrService.generatePng(topUp.getSoTien().longValue(), topUp.getNoiDung());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noCache())
                .body(png);
    }

    @PostMapping("/vi/nap-tien/{id}/bao-da-chuyen")
    public String reportTopUp(Authentication authentication, @PathVariable Long id,
                              RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        topUpService.customerReported(id, user);
        redirectAttributes.addFlashAttribute("success",
                "Đã gửi xác nhận đã chuyển khoản nạp ví. Quản trị viên sẽ duyệt trong giây lát.");
        return "redirect:/vi/nap-tien/" + id;
    }

    @PostMapping("/vi/nap-tien/{id}/gia-lap")
    public String simulateTopUp(Authentication authentication, @PathVariable Long id,
                                RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (!settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            redirectAttributes.addFlashAttribute("error", "Chế độ mô phỏng đang tắt.");
            return "redirect:/vi/nap-tien/" + id;
        }
        TopUp topUp = topUpService.getForUser(id, user);
        topUpService.confirm(topUp.getId(), user);
        redirectAttributes.addFlashAttribute("success", "Đã mô phỏng nạp tiền thành công vào ví BookNest!");
        return "redirect:/vi";
    }

    @PostMapping("/vi/rut-tien")
    public String requestWithdraw(Authentication authentication,
                                  @Valid @ModelAttribute("withdrawForm") WithdrawForm form,
                                  BindingResult result,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (result.hasErrors()) {
            populateWalletModel(model, user, 0, new TopUpForm(), form);
            return "wallet/index";
        }
        try {
            withdrawService.create(user, form);
            redirectAttributes.addFlashAttribute("success",
                    "Đã tạo yêu cầu rút tiền thành công. Số tiền đã được tạm giữ chờ quản trị viên chuyển khoản.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/vi";
    }

    private void populateWalletModel(Model model, User user, int page,
                                     TopUpForm topUpForm, WithdrawForm withdrawForm) {
        Wallet wallet = walletService.getByUser(user);
        model.addAttribute("wallet", wallet);
        model.addAttribute("heldDeposit", walletService.getHeldDeposit(user.getId()));
        model.addAttribute("availableBalance", walletService.getAvailable(wallet));
        model.addAttribute("transactions", walletService.history(user, PageRequest.of(Math.max(0, page), 12)));
        model.addAttribute("topUps", topUpService.listForUser(user, PageRequest.of(0, 10)));
        model.addAttribute("withdrawals", withdrawService.listForUser(user, PageRequest.of(0, 10)));
        model.addAttribute("topUpForm", topUpForm);
        model.addAttribute("withdrawForm", withdrawForm);
        model.addAttribute("minTopUp", settingService.getDecimal(SettingsKeys.MIN_TOPUP, "10000"));
        model.addAttribute("maxTopUp", settingService.getDecimal(SettingsKeys.MAX_TOPUP, "100000000"));
        model.addAttribute("minWithdraw", settingService.getDecimal(SettingsKeys.MIN_WITHDRAW, "50000"));
        model.addAttribute("demoMode", settingService.getBoolean(SettingsKeys.DEMO_MODE, true));
    }
}
