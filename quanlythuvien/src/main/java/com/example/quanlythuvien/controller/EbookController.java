package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.EbookAccess;
import com.example.quanlythuvien.entity.EbookOrder;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.EbookOrderStatus;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.BookService;
import com.example.quanlythuvien.service.CategoryService;
import com.example.quanlythuvien.service.EbookService;
import com.example.quanlythuvien.service.PdfService;
import com.example.quanlythuvien.service.QrService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import com.example.quanlythuvien.service.UserService;
import com.example.quanlythuvien.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class EbookController {

    private final EbookService ebookService;
    private final BookService bookService;
    private final CategoryService categoryService;
    private final PdfService pdfService;
    private final UserService userService;
    private final WalletService walletService;
    private final QrService qrService;
    private final SettingService settingService;

    @GetMapping("/ebook")
    public String store(@RequestParam(required = false) String kw,
                        @RequestParam(required = false) Long theLoai,
                        @RequestParam(defaultValue = "moi-nhat") String sort,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        Model model) {
        Page<Book> books = bookService.searchPublic(kw, theLoai, true, page, size, sort);
        model.addAttribute("books", books);
        model.addAttribute("kw", kw);
        model.addAttribute("theLoaiId", theLoai);
        model.addAttribute("sort", sort);
        model.addAttribute("categories", categoryService.findAll());
        return "ebook/store";
    }

    @GetMapping("/ebook/{id}")
    public String detailRedirect(@PathVariable Long id) {
        return "redirect:/sach/" + id;
    }

    @PostMapping("/ebook/mua/{id}")
    public String buy(Authentication authentication,
                      @PathVariable Long id,
                      @RequestParam(defaultValue = "WALLET") PaymentMethod phuongThuc,
                      RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        try {
            EbookOrder order = ebookService.buy(user, id, phuongThuc);
            if (order.getTrangThai() == EbookOrderStatus.PAID) {
                redirectAttributes.addFlashAttribute("success",
                        "Đã mở khóa sách điện tử! Chúc bạn đọc sách vui vẻ.");
                return "redirect:/ebook/doc/" + id;
            }
            if (phuongThuc == PaymentMethod.VNPAY) {
                return "redirect:/vnpay/pay?type=EBOOK&id=" + order.getId();
            }
            return "redirect:/ebook/thanh-toan/" + order.getId();
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/sach/" + id;
        }
    }

    @GetMapping("/ebook/thanh-toan/{orderId}")
    public String paymentQr(Authentication authentication, @PathVariable Long orderId, Model model) {
        User user = userService.requireUser(authentication);
        EbookOrder order = ebookService.getOrderForUser(orderId, user);
        if (order.getTrangThai() == EbookOrderStatus.PAID) {
            return "redirect:/ebook/doc/" + order.getSach().getId();
        }
        model.addAttribute("order", order);
        model.addAttribute("bank", qrService.getBankInfo());
        model.addAttribute("qrUrl", "/qr/ebook/" + orderId + ".png");
        model.addAttribute("quickLinkUrl", qrService.vietQrQuickLink(order.getGia().longValue(), order.getMaDon()));
        model.addAttribute("demoMode", settingService.getBoolean(SettingsKeys.DEMO_MODE, true));
        return "ebook/payment-qr";
    }

    @GetMapping(value = "/qr/ebook/{orderId}.png", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> qrImage(@PathVariable Long orderId) {
        EbookOrder order = ebookService.getOrder(orderId);
        byte[] png = qrService.generatePng(order.getGia().longValue(), order.getMaDon());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noCache())
                .body(png);
    }

    @PostMapping("/ebook/thanh-toan/{orderId}/bao-da-chuyen")
    public String reportTransfer(Authentication authentication, @PathVariable Long orderId,
                                 RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        ebookService.customerReported(orderId, user);
        redirectAttributes.addFlashAttribute("success",
                "Đã thông báo chuyển khoản. Nhân viên sẽ kiểm tra và mở khóa sách điện tử.");
        return "redirect:/ebook/thanh-toan/" + orderId;
    }

    @PostMapping("/ebook/thanh-toan/{orderId}/gia-lap")
    public String simulatePayment(Authentication authentication, @PathVariable Long orderId,
                                  RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (!settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            redirectAttributes.addFlashAttribute("error", "Chế độ mô phỏng đang tắt.");
            return "redirect:/ebook/thanh-toan/" + orderId;
        }
        ebookService.getOrderForUser(orderId, user);
        EbookOrder order = ebookService.markPaid(orderId, "Mô phỏng thanh toán VietQR");
        redirectAttributes.addFlashAttribute("success",
                "Đã mô phỏng thanh toán thành công và mở khóa \"" + order.getSach().getTenSach() + "\"!");
        return "redirect:/ebook/doc/" + order.getSach().getId();
    }

    @GetMapping("/ebook/cua-toi")
    public String myShelf(Authentication authentication,
                          @RequestParam(defaultValue = "0") int page,
                          Model model) {
        User user = userService.requireUser(authentication);
        model.addAttribute("shelf", ebookService.myShelf(user));
        model.addAttribute("ebookOrders", ebookService.listForUser(user, PageRequest.of(Math.max(0, page), 10)));
        model.addAttribute("walletAvailable", walletService.getAvailable(user));
        return "ebook/my-shelf";
    }

    @GetMapping("/ebook/doc/{bookId}")
    public String reader(Authentication authentication, @PathVariable Long bookId, Model model) {
        User user = userService.requireUser(authentication);
        Book book = bookService.get(bookId);
        if (!ebookService.canPreview(book)) {
            throw new BusinessException("Sách này chưa có phiên bản điện tử.");
        }
        EbookAccess access = ebookService.getAccess(user, book);
        int totalPages = ebookService.getTotalPages(book);
        boolean canReadFull = access != null;
        int currentPage = access != null ? Math.max(1, Math.min(access.getTrangDangDoc(), totalPages)) : 1;

        model.addAttribute("book", book);
        model.addAttribute("access", access);
        model.addAttribute("canReadFull", canReadFull);
        model.addAttribute("previewLimit", 3);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("hasRealPdf", book.getFileEbook() != null && !book.getFileEbook().isBlank());
        model.addAttribute("walletAvailable", walletService.getAvailable(user));
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "ebook/reader";
    }

    @GetMapping("/ebook/xem-thu/{bookId}")
    public String preview(Authentication authentication, @PathVariable Long bookId, Model model) {
        User user = userService.getCurrentUser(authentication).orElse(null);
        Book book = bookService.get(bookId);
        if (!ebookService.canPreview(book)) {
            throw new BusinessException("Sách này chưa có bản đọc thử điện tử.");
        }
        EbookAccess access = user == null ? null : ebookService.getAccess(user, book);
        int totalPages = ebookService.getTotalPages(book);
        model.addAttribute("book", book);
        model.addAttribute("access", access);
        model.addAttribute("canReadFull", access != null);
        model.addAttribute("previewLimit", 3);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("currentPage", access != null ? access.getTrangDangDoc() : 1);
        model.addAttribute("hasRealPdf", book.getFileEbook() != null && !book.getFileEbook().isBlank());
        model.addAttribute("walletAvailable", user == null ? java.math.BigDecimal.ZERO : walletService.getAvailable(user));
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "ebook/reader";
    }

    @GetMapping(value = {"/ebook/doc/{bookId}/trang/{page}.png", "/ebook/xem-thu/{bookId}/trang/{page}.png"},
            produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> pageImage(Authentication authentication,
                                            @PathVariable Long bookId,
                                            @PathVariable int page) {
        User user = userService.getCurrentUser(authentication).orElse(null);
        Book book = bookService.get(bookId);
        if (!ebookService.canReadPage(user, book, page)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        byte[] png = pdfService.renderPage(book, page);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noCache())
                .body(png);
    }

    @PostMapping("/ebook/doc/{bookId}/tien-do")
    @ResponseBody
    public Map<String, Object> saveProgress(Authentication authentication,
                                            @PathVariable Long bookId,
                                            @RequestParam int page) {
        User user = userService.requireUser(authentication);
        ebookService.saveProgress(user, bookId, page);
        EbookAccess access = ebookService.getAccess(user, bookService.get(bookId));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("trangDangDoc", access.getTrangDangDoc());
        res.put("tongTrang", access.getTongTrang());
        res.put("phanTramDaDoc", access.getPhanTramDaDoc());
        res.put("daDocXong", access.isDaDocXong());
        return res;
    }
}
