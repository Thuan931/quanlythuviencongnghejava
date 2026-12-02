package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.DashboardStats;
import com.example.quanlythuvien.dto.ReportData;
import com.example.quanlythuvien.service.BookService;
import com.example.quanlythuvien.service.ExcelService;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final ReportService reportService;
    private final OrderService orderService;
    private final BookService bookService;
    private final ExcelService excelService;

    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        DashboardStats stats = reportService.dashboard();
        model.addAttribute("stats", stats);
        model.addAttribute("revenuePoints", reportService.lastDays(14));
        model.addAttribute("statusSummary", orderService.statusSummary());
        model.addAttribute("recentOrders", orderService.recent(8));
        model.addAttribute("lowStockBooks", bookService.lowStock(5, 8));
        model.addAttribute("overdueOrders", orderService.findOverdue());
        return "admin/dashboard";
    }

    @GetMapping("/bao-cao")
    public String report(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
                         Model model) {
        LocalDate end = denNgay == null ? LocalDate.now() : denNgay;
        LocalDate start = tuNgay == null ? end.minusDays(29) : tuNgay;
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        ReportData report = reportService.buildReport(start, end);
        model.addAttribute("report", report);
        model.addAttribute("tuNgay", start);
        model.addAttribute("denNgay", end);
        return "admin/report";
    }

    @GetMapping("/bao-cao/in")
    public String printReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
                              Model model) {
        LocalDate end = denNgay == null ? LocalDate.now() : denNgay;
        LocalDate start = tuNgay == null ? end.minusDays(29) : tuNgay;
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        ReportData report = reportService.buildReport(start, end);
        model.addAttribute("report", report);
        model.addAttribute("tuNgay", start);
        model.addAttribute("denNgay", end);
        model.addAttribute("printedAt", java.time.LocalDateTime.now());
        return "admin/report-print";
    }

    @GetMapping("/bao-cao/xuat-excel")
    public ResponseEntity<byte[]> exportReportExcel(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        LocalDate end = denNgay == null ? LocalDate.now() : denNgay;
        LocalDate start = tuNgay == null ? end.minusDays(29) : tuNgay;
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        ReportData report = reportService.buildReport(start, end);
        byte[] bytes = excelService.exportReport(report);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("bao-cao-booknest-" + start + "-den-" + end + ".xlsx", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
