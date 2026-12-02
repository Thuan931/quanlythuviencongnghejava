package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.BookForm;
import com.example.quanlythuvien.dto.CategoryForm;
import com.example.quanlythuvien.dto.ExcelImportResult;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.BookStatus;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.BookService;
import com.example.quanlythuvien.service.CategoryService;
import com.example.quanlythuvien.service.ExcelService;
import com.example.quanlythuvien.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminBookController {

    private static final MediaType XLSX_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final BookService bookService;
    private final CategoryService categoryService;
    private final ExcelService excelService;
    private final UserService userService;

    @GetMapping("/sach")
    public String list(@RequestParam(required = false) String kw,
                       @RequestParam(required = false) Long theLoai,
                       @RequestParam(required = false) BookStatus status,
                       @RequestParam(required = false) Boolean ebook,
                       @RequestParam(defaultValue = "moi-nhat") String sort,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "12") int size,
                       Model model) {
        Sort sortSpec = switch (sort) {
            case "ma-az" -> Sort.by(Sort.Direction.ASC, "maSach");
            case "ten-az" -> Sort.by(Sort.Direction.ASC, "tenSach");
            case "ton-tang" -> Sort.by(Sort.Direction.ASC, "soLuongCon");
            case "gia-giam" -> Sort.by(Sort.Direction.DESC, "giaBia");
            default -> Sort.by(Sort.Direction.DESC, "ngayTao");
        };
        Page<Book> books = bookService.searchAdmin(kw, theLoai, status, ebook,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(50, size)), sortSpec));
        model.addAttribute("books", books);
        model.addAttribute("kw", kw);
        model.addAttribute("theLoaiId", theLoai);
        model.addAttribute("status", status);
        model.addAttribute("ebook", ebook);
        model.addAttribute("sort", sort);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("statuses", BookStatus.values());
        return "admin/books/list";
    }

    @GetMapping("/sach/them")
    public String addForm(Model model) {
        BookForm form = new BookForm();
        form.setMaSach(bookService.suggestNextMaSach());
        form.setSoLuongTong(5);
        form.setSoLuongCon(5);
        model.addAttribute("form", form);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("statuses", BookStatus.values());
        model.addAttribute("isEdit", false);
        return "admin/books/form";
    }

    @GetMapping("/sach/sua/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        Book book = bookService.get(id);
        model.addAttribute("form", bookService.toForm(book));
        model.addAttribute("book", book);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("statuses", BookStatus.values());
        model.addAttribute("isEdit", true);
        return "admin/books/form";
    }

    @PostMapping("/sach/luu")
    public String save(@Valid @ModelAttribute("form") BookForm form,
                       BindingResult result,
                       Authentication authentication,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.findAll());
            model.addAttribute("statuses", BookStatus.values());
            model.addAttribute("isEdit", form.getId() != null);
            return "admin/books/form";
        }
        try {
            User staff = userService.requireUser(authentication);
            Book saved = bookService.save(form, staff);
            redirectAttributes.addFlashAttribute("success",
                    "Đã lưu sách \"" + saved.getTenSach() + "\" (" + saved.getMaSach() + ").");
            return "redirect:/admin/sach";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("categories", categoryService.findAll());
            model.addAttribute("statuses", BookStatus.values());
            model.addAttribute("isEdit", form.getId() != null);
            return "admin/books/form";
        }
    }

    @PostMapping("/sach/{id}/upload-ebook")
    public String uploadEbook(@PathVariable Long id,
                              @RequestParam("file") MultipartFile file,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        try {
            User staff = userService.requireUser(authentication);
            Book book = bookService.uploadEbook(id, file, staff);
            redirectAttributes.addFlashAttribute("success",
                    "Đã tải lên PDF thành công cho \"" + book.getTenSach() + "\" (" + book.getSoTrang() + " trang).");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/sach/sua/" + id;
    }

    @PostMapping("/sach/{id}/trang-thai")
    public String toggleStatus(@PathVariable Long id, Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        User staff = userService.requireUser(authentication);
        bookService.toggleStatus(id, staff);
        redirectAttributes.addFlashAttribute("success", "Đã cập nhật trạng thái hiển thị sách.");
        return "redirect:/admin/sach";
    }

    @PostMapping("/sach/{id}/xoa")
    public String deleteBook(@PathVariable Long id, Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            User staff = userService.requireUser(authentication);
            bookService.delete(id, staff);
            redirectAttributes.addFlashAttribute("success", "Đã xóa sách khỏi hệ thống.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/sach";
    }

    @GetMapping("/sach/excel")
    public String excelPage(Model model) {
        model.addAttribute("totalBooks", bookService.countAll());
        model.addAttribute("categories", categoryService.findAll());
        return "admin/books/excel";
    }

    @GetMapping("/sach/excel/mau")
    public ResponseEntity<byte[]> downloadTemplate() {
        byte[] bytes = excelService.generateBookTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX_TYPE);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("mau-nhap-sach-hang-loat.xlsx", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @GetMapping("/sach/excel/xuat")
    public ResponseEntity<byte[]> exportBooksExcel() {
        byte[] bytes = excelService.exportBooks();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX_TYPE);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("danh-sach-sach-booknest.xlsx", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @PostMapping("/sach/excel/nhap")
    public String importBooksExcel(@RequestParam("file") MultipartFile file,
                                   @RequestParam(defaultValue = "false") boolean capNhatNeuTrung,
                                   Authentication authentication,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        try {
            User staff = userService.requireUser(authentication);
            ExcelImportResult result = excelService.importBooks(file, capNhatNeuTrung, staff);
            model.addAttribute("importResult", result);
            model.addAttribute("totalBooks", bookService.countAll());
            model.addAttribute("categories", categoryService.findAll());
            if (result.successCount() > 0) {
                model.addAttribute("success", "Đã nhập thành công " + result.successCount() + " đầu sách (tạo mới "
                        + result.createdCount() + ", cập nhật " + result.updatedCount() + ").");
            } else {
                model.addAttribute("error", "Không có dòng sách nào được nhập. Vui lòng xem chi tiết lỗi bên dưới.");
            }
            return "admin/books/excel";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/admin/sach/excel";
        }
    }

    @GetMapping("/the-loai")
    public String categories(@RequestParam(required = false) Long editId, Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("form", editId == null ? new CategoryForm() : categoryService.toForm(categoryService.get(editId)));
        return "admin/categories";
    }

    @PostMapping("/the-loai/luu")
    public String saveCategory(@Valid @ModelAttribute("form") CategoryForm form,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.findAll());
            return "admin/categories";
        }
        try {
            categoryService.save(form);
            redirectAttributes.addFlashAttribute("success", "Đã lưu thể loại.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/the-loai";
    }

    @PostMapping("/the-loai/{id}/xoa")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.delete(id);
            redirectAttributes.addFlashAttribute("success", "Đã xóa thể loại.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/the-loai";
    }
}
