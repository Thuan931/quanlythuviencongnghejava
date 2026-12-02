package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.ConcurrencyTestResult;
import com.example.quanlythuvien.dto.NetworkTestResult;
import com.example.quanlythuvien.network.LibrarySocketServer;
import com.example.quanlythuvien.repository.NetworkLogRepository;
import com.example.quanlythuvien.repository.TaskLogRepository;
import com.example.quanlythuvien.service.ConcurrencyTestService;
import com.example.quanlythuvien.service.NetworkTestService;
import com.example.quanlythuvien.service.ScheduledTasks;
import com.example.quanlythuvien.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/he-thong")
@RequiredArgsConstructor
public class AdminSystemController {

    private final ConcurrencyTestService concurrencyTestService;
    private final NetworkTestService networkTestService;
    private final LibrarySocketServer socketServer;
    private final NotificationWebSocketHandler webSocketHandler;
    private final TaskLogRepository taskLogRepository;
    private final NetworkLogRepository networkLogRepository;
    private final ScheduledTasks scheduledTasks;

    @GetMapping
    public String index(Model model) {
        populateSystemModel(model);
        return "admin/system";
    }

    @PostMapping("/test-vi")
    public String testWalletConcurrency(Model model) {
        ConcurrencyTestResult result = concurrencyTestService.testWalletDebit();
        model.addAttribute("walletTestResult", result);
        populateSystemModel(model);
        return "admin/system";
    }

    @PostMapping("/test-ton-kho")
    public String testStockConcurrency(Model model) {
        ConcurrencyTestResult result = concurrencyTestService.testStockDecrement();
        model.addAttribute("stockTestResult", result);
        populateSystemModel(model);
        return "admin/system";
    }

    @PostMapping("/test-socket")
    public String testSocketClients(@RequestParam(defaultValue = "5") int soClient, Model model) {
        NetworkTestResult result = networkTestService.testClients(soClient);
        model.addAttribute("networkTestResult", result);
        populateSystemModel(model);
        return "admin/system";
    }

    @PostMapping("/chay-nhac-tra")
    public String triggerRemindJob(RedirectAttributes redirectAttributes) {
        scheduledTasks.remindReturnDates();
        redirectAttributes.addFlashAttribute("success", "Đã chạy tác vụ nhắc hạn trả sách trên luồng nền.");
        return "redirect:/admin/he-thong";
    }

    @PostMapping("/chay-huy-don")
    public String triggerCancelJob(RedirectAttributes redirectAttributes) {
        scheduledTasks.cancelExpiredPayments();
        redirectAttributes.addFlashAttribute("success", "Đã chạy tác vụ kiểm tra và hủy đơn quá hạn thanh toán.");
        return "redirect:/admin/he-thong";
    }

    private void populateSystemModel(Model model) {
        model.addAttribute("socketRunning", socketServer.isRunning());
        model.addAttribute("socketPort", socketServer.getPort());
        model.addAttribute("wsActiveSessions", webSocketHandler.getActiveSessionCount());
        model.addAttribute("wsActiveUsers", webSocketHandler.getActiveUserCount());
        model.addAttribute("wsStaffSessions", webSocketHandler.getStaffSessionCount());
        model.addAttribute("taskLogs", taskLogRepository.findTop100ByOrderByNgayTaoDesc());
        model.addAttribute("networkLogs", networkLogRepository.findTop50ByOrderByNgayTaoDesc());
    }
}
