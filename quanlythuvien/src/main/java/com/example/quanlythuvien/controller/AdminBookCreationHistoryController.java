package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.BookCreationLog;
import com.example.quanlythuvien.enums.BookCreationMethod;
import com.example.quanlythuvien.service.BookCreationHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/lich-su-them-sach")
@RequiredArgsConstructor
public class AdminBookCreationHistoryController {

    private final BookCreationHistoryService historyService;

    @GetMapping
    public String list(@RequestParam(required = false) String kw,
                       @RequestParam(required = false) BookCreationMethod method,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "12") int size,
                       Model model) {
        Page<BookCreationLog> logs = historyService.search(kw, method,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(50, size)),
                        Sort.by(Sort.Direction.DESC, "ngayTao")));
        model.addAttribute("logs", logs);
        model.addAttribute("kw", kw);
        model.addAttribute("method", method);
        model.addAttribute("methods", BookCreationMethod.values());
        return "admin/book-creation-history/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("log", historyService.get(id));
        return "admin/book-creation-history/detail";
    }
}
