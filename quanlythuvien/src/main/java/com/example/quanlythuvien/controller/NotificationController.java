package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.Notification;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.service.NotificationService;
import com.example.quanlythuvien.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/thong-bao")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    @GetMapping
    public String list(Authentication authentication,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        User user = userService.requireUser(authentication);
        model.addAttribute("notifications",
                notificationService.listForUser(user.getId(), PageRequest.of(Math.max(0, page), 15)));
        model.addAttribute("unreadCount", notificationService.countUnread(user.getId()));
        return "account/notifications";
    }

    @PostMapping("/{id}/doc")
    public String markRead(Authentication authentication, @PathVariable Long id,
                           @RequestParam(defaultValue = "false") boolean follow) {
        User user = userService.requireUser(authentication);
        Notification n = notificationService.getForUser(id, user);
        notificationService.danhDauDaDoc(id, user);
        if (follow && n.getLink() != null && !n.getLink().isBlank()) {
            return "redirect:" + n.getLink();
        }
        return "redirect:/thong-bao";
    }

    @PostMapping("/doc-tat-ca")
    public String markAllRead(Authentication authentication, RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        notificationService.danhDauTatCa(user.getId());
        redirectAttributes.addFlashAttribute("success", "Đã đánh dấu toàn bộ thông báo là đã đọc.");
        return "redirect:/thong-bao";
    }

    @GetMapping("/moi-nhat")
    @ResponseBody
    public Map<String, Object> latestJson(Authentication authentication) {
        User user = userService.requireUser(authentication);
        List<Map<String, Object>> items = notificationService.recent(user.getId()).stream().map(n -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("tieuDe", n.getTieuDe());
            m.put("noiDung", n.getNoiDung());
            m.put("loai", n.getLoai().name());
            m.put("link", n.getLink());
            m.put("daDoc", n.isDaDoc());
            m.put("ngayTao", n.getNgayTao().toString());
            return m;
        }).toList();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("unreadCount", notificationService.countUnread(user.getId()));
        resp.put("items", items);
        return resp;
    }
}
