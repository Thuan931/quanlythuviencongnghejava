package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.EbookOrderStatus;
import com.example.quanlythuvien.enums.TopUpStatus;
import com.example.quanlythuvien.enums.WithdrawStatus;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.EbookService;
import com.example.quanlythuvien.service.TopUpService;
import com.example.quanlythuvien.service.UserService;
import com.example.quanlythuvien.service.WalletService;
import com.example.quanlythuvien.service.WithdrawService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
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

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminFinanceController {

    private final TopUpService topUpService;
    private final WithdrawService withdrawService;
    private final EbookService ebookService;
    private final WalletService walletService;
    private final UserService userService;

    @GetMapping("/thanh-toan/nap-tien")
    public String topUps(@RequestParam(required = false) TopUpStatus status,
                         @RequestParam(defaultValue = "0") int page,
                         Model model) {
        model.addAttribute("topUps", topUpService.listAdmin(status, PageRequest.of(Math.max(0, page), 15)));
        model.addAttribute("status", status);
        model.addAttribute("statuses", TopUpStatus.values());
        model.addAttribute("pendingCount", topUpService.countPending());
        model.addAttribute("sumConfirmed", topUpService.sumConfirmed());
        return "admin/finance/topups";
    }

    @PostMapping("/thanh-toan/nap-tien/{id}/duyet")
    public String approveTopUp(Authentication authentication, @PathVariable Long id,
                               RedirectAttributes redirectAttributes) {
        User admin = userService.requireUser(authentication);
        try {
            topUpService.confirm(id, admin);
            redirectAttributes.addFlashAttribute("success", "Đã xác nhận nạp tiền và cộng số dư vào ví độc giả.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/thanh-toan/nap-tien";
    }

    @PostMapping("/thanh-toan/nap-tien/{id}/huy")
    public String cancelTopUp(Authentication authentication, @PathVariable Long id,
                              @RequestParam(required = false) String lyDo,
                              RedirectAttributes redirectAttributes) {
        User admin = userService.requireUser(authentication);
        try {
            topUpService.cancel(id, admin, lyDo);
            redirectAttributes.addFlashAttribute("success", "Đã hủy giao dịch nạp tiền.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/thanh-toan/nap-tien";
    }

    @GetMapping("/thanh-toan/rut-tien")
    public String withdrawals(@RequestParam(required = false) WithdrawStatus status,
                              @RequestParam(defaultValue = "0") int page,
                              Model model) {
        model.addAttribute("withdrawals", withdrawService.listAdmin(status, PageRequest.of(Math.max(0, page), 15)));
        model.addAttribute("status", status);
        model.addAttribute("statuses", WithdrawStatus.values());
        model.addAttribute("pendingCount", withdrawService.countPending());
        model.addAttribute("sumApproved", withdrawService.sumApproved());
        return "admin/finance/withdrawals";
    }

    @PostMapping("/thanh-toan/rut-tien/{id}/duyet")
    public String approveWithdraw(Authentication authentication, @PathVariable Long id,
                                  @RequestParam(required = false) String ghiChu,
                                  RedirectAttributes redirectAttributes) {
        User admin = userService.requireUser(authentication);
        try {
            withdrawService.approve(id, admin, ghiChu);
            redirectAttributes.addFlashAttribute("success", "Đã duyệt yêu cầu rút tiền.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/thanh-toan/rut-tien";
    }

    @PostMapping("/thanh-toan/rut-tien/{id}/tu-choi")
    public String rejectWithdraw(Authentication authentication, @PathVariable Long id,
                                 @RequestParam(required = false) String lyDo,
                                 RedirectAttributes redirectAttributes) {
        User admin = userService.requireUser(authentication);
        try {
            withdrawService.reject(id, admin, lyDo);
            redirectAttributes.addFlashAttribute("success", "Đã từ chối yêu cầu và hoàn tiền về ví độc giả.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/thanh-toan/rut-tien";
    }

    @GetMapping("/ebook")
    public String ebookOrders(@RequestParam(required = false) EbookOrderStatus status,
                              @RequestParam(defaultValue = "0") int page,
                              Model model) {
        model.addAttribute("orders", ebookService.listAdmin(status, PageRequest.of(Math.max(0, page), 15)));
        model.addAttribute("status", status);
        model.addAttribute("statuses", EbookOrderStatus.values());
        model.addAttribute("pendingCount", ebookService.countPendingOrders());
        model.addAttribute("totalSales", ebookService.countSales());
        return "admin/finance/ebooks";
    }

    @PostMapping("/ebook/{id}/duyet")
    public String confirmEbookOrder(Authentication authentication, @PathVariable Long id,
                                    RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            ebookService.markPaid(id, staff.getHoTen());
            redirectAttributes.addFlashAttribute("success", "Đã xác nhận thanh toán và mở khóa sách điện tử.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/ebook";
    }

    @PostMapping("/ebook/{id}/huy")
    public String cancelEbookOrder(Authentication authentication, @PathVariable Long id,
                                   RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        try {
            ebookService.cancel(id, staff);
            redirectAttributes.addFlashAttribute("success", "Đã hủy đơn sách điện tử.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/ebook";
    }

    @PostMapping("/vi/{userId}/dieu-chinh")
    @PreAuthorize("hasRole('ADMIN')")
    public String adjustWallet(Authentication authentication,
                               @PathVariable Long userId,
                               @RequestParam BigDecimal soTien,
                               @RequestParam String lyDo,
                               RedirectAttributes redirectAttributes) {
        User admin = userService.requireUser(authentication);
        try {
            User target = userService.findById(userId);
            walletService.adjust(target, soTien, lyDo, admin);
            redirectAttributes.addFlashAttribute("success", "Đã điều chỉnh số dư ví cho " + target.getHoTen() + ".");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/nguoi-dung/" + userId;
    }
}
