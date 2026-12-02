package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.network.LibrarySocketServer;
import com.example.quanlythuvien.service.BookService;
import com.example.quanlythuvien.service.CategoryService;
import com.example.quanlythuvien.service.PricingService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicApiController {

    private final BookService bookService;
    private final CategoryService categoryService;
    private final PricingService pricingService;
    private final SettingService settingService;
    private final LibrarySocketServer socketServer;

    @GetMapping("/sach")
    public Map<String, Object> books(@RequestParam(required = false) String kw,
                                     @RequestParam(required = false) Long theLoai,
                                     @RequestParam(defaultValue = "false") boolean ebook,
                                     @RequestParam(defaultValue = "moi-nhat") String sort,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "12") int size) {
        Page<Book> result = bookService.searchPublic(kw, theLoai, ebook, page, size, sort);
        List<Map<String, Object>> items = result.getContent().stream().map(this::toBookMap).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", items);
        body.put("page", result.getNumber());
        body.put("totalPages", result.getTotalPages());
        body.put("totalElements", result.getTotalElements());
        return body;
    }

    @GetMapping("/sach/{id}")
    public Map<String, Object> bookDetail(@PathVariable Long id) {
        Book book = bookService.get(id);
        Map<String, Object> map = toBookMap(book);
        map.put("moTa", book.getMoTa());
        map.put("soTrang", book.getSoTrang());
        map.put("phiThueMacDinh", pricingService.getDefaultRentalFee(book));
        map.put("tienCocMacDinh", pricingService.getDefaultDeposit(book));
        return map;
    }

    @GetMapping("/the-loai")
    public List<Map<String, Object>> categories() {
        return categoryService.findAll().stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("tenTheLoai", c.getTenTheLoai());
            m.put("moTa", c.getMoTa());
            m.put("icon", c.getIcon());
            return m;
        }).toList();
    }

    @GetMapping("/cau-hinh")
    public Map<String, Object> publicConfig() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tenThuongHieu", settingService.get(SettingsKeys.SITE_NAME, "BookNest"));
        m.put("khauHieu", settingService.get(SettingsKeys.SITE_SLOGAN));
        m.put("policySummary", pricingService.getRentalPolicySummary());
        m.put("rentalPeriodDays", pricingService.getRentalPeriodDays());
        m.put("maxRentalDays", pricingService.getMaxRentalDays());
        m.put("rentalFeePercent", pricingService.getRentalFeePercent());
        m.put("depositMultiplier", pricingService.getDepositMultiplier());
        return m;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "UP");
        m.put("socketRunning", socketServer.isRunning());
        m.put("socketPort", socketServer.getPort());
        m.put("totalBooks", bookService.countAll());
        m.put("totalCategories", categoryService.count());
        return m;
    }

    private Map<String, Object> toBookMap(Book b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("maSach", b.getMaSach());
        m.put("tenSach", b.getTenSach());
        m.put("tacGia", b.getTacGia());
        m.put("nhaXuatBan", b.getNhaXuatBan());
        m.put("namXuatBan", b.getNamXuatBan());
        m.put("theLoai", b.getTheLoai() == null ? null : b.getTheLoai().getTenTheLoai());
        m.put("giaBia", b.getGiaBia());
        m.put("giaBanEbook", b.getGiaBanEbook());
        m.put("soLuongTong", b.getSoLuongTong());
        m.put("soLuongCon", b.getSoLuongCon());
        m.put("hinhAnh", b.getHinhAnh());
        m.put("coEbook", b.isCoEbook());
        m.put("choThue", b.isChoThue());
        m.put("diemTrungBinh", b.getDiemTrungBinh());
        return m;
    }
}
