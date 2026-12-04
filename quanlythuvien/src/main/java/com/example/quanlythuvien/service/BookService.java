package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.BookForm;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.Category;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.BookStatus;
import com.example.quanlythuvien.enums.BookCreationMethod;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.CartItemRepository;
import com.example.quanlythuvien.repository.CategoryRepository;
import com.example.quanlythuvien.repository.EbookAccessRepository;
import com.example.quanlythuvien.repository.EbookOrderRepository;
import com.example.quanlythuvien.repository.FavoriteRepository;
import com.example.quanlythuvien.repository.RentalOrderItemRepository;
import com.example.quanlythuvien.repository.ReviewRepository;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final RentalOrderItemRepository orderItemRepository;
    private final ReviewRepository reviewRepository;
    private final CartItemRepository cartItemRepository;
    private final FavoriteRepository favoriteRepository;
    private final EbookAccessRepository ebookAccessRepository;
    private final EbookOrderRepository ebookOrderRepository;
    private final FileStorageService fileStorageService;
    private final PdfService pdfService;
    private final BookCreationHistoryService bookCreationHistoryService;

    public Page<Book> searchPublic(String keyword, Long categoryId, boolean chiEbook, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return bookRepository.searchPublic(kw, categoryId, chiEbook, BookStatus.ACTIVE, pageable);
    }

    public Page<Book> searchPublic(String keyword, Long categoryId, boolean chiEbook,
                                   int page, int size, String sortKey) {
        Sort sort = switch (sortKey == null ? "moi-nhat" : sortKey) {
            case "pho-bien" -> Sort.by(Sort.Direction.DESC, "luotThue").and(Sort.by(Sort.Direction.DESC, "diemTrungBinh"));
            case "danh-gia" -> Sort.by(Sort.Direction.DESC, "diemTrungBinh").and(Sort.by(Sort.Direction.DESC, "soDanhGia"));
            case "gia-tang" -> Sort.by(Sort.Direction.ASC, "giaBia");
            case "gia-giam" -> Sort.by(Sort.Direction.DESC, "giaBia");
            case "ten-az" -> Sort.by(Sort.Direction.ASC, "tenSach");
            default -> Sort.by(Sort.Direction.DESC, "ngayTao");
        };
        return searchPublic(keyword, categoryId, chiEbook,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(48, size)), sort));
    }

    public Page<Book> searchAdmin(String keyword, Long categoryId, BookStatus status, Boolean chiEbook,
                                  Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return bookRepository.searchAdmin(kw, categoryId, status, chiEbook, pageable);
    }

    public Book get(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách."));
    }

    public Book getByMaSach(String maSach) {
        return bookRepository.findByMaSach(maSach)
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách có mã " + maSach + "."));
    }

    public List<Book> latest() {
        return bookRepository.findTop8ByTrangThaiOrderByNgayTaoDesc(BookStatus.ACTIVE);
    }

    public List<Book> bestSellers() {
        return bookRepository.findTop8ByTrangThaiOrderByLuotThueDescDiemTrungBinhDesc(BookStatus.ACTIVE);
    }

    public List<Book> newEbooks() {
        return bookRepository.findTop8ByTrangThaiAndCoEbookTrueOrderByNgayTaoDesc(BookStatus.ACTIVE);
    }

    public List<Book> trending(int limit) {
        return bookRepository.findTrending(BookStatus.ACTIVE, PageRequest.of(0, Math.max(1, limit)));
    }

    public List<Book> related(Book book, int limit) {
        if (book == null || book.getTheLoai() == null) {
            return latest();
        }
        return bookRepository.findTop6ByTheLoaiIdAndTrangThaiAndIdNotOrderByLuotThueDesc(
                book.getTheLoai().getId(), BookStatus.ACTIVE, book.getId());
    }

    public List<Book> lowStock(int threshold, int limit) {
        return bookRepository.findSapHet(BookStatus.ACTIVE, threshold, PageRequest.of(0, Math.max(1, limit)));
    }

    public Page<Book> adminPage(String keyword, Long categoryId, BookStatus status, Boolean chiEbook,
                                int page, int size) {
        return searchAdmin(keyword, categoryId, status, chiEbook,
                PageRequest.of(Math.max(0, page), Math.max(1, size), Sort.by(Sort.Direction.DESC, "ngayTao")));
    }

    @Transactional
    public void incrementView(Book book) {
        if (book == null) {
            return;
        }
        book.setLuotXem(book.getLuotXem() + 1);
        bookRepository.save(book);
    }

    @Transactional
    public Book save(BookForm form) {
        return save(form, null);
    }

    @Transactional
    public Book save(BookForm form, User creator) {
        boolean creating = form.getId() == null;
        Book book = form.getId() == null ? new Book()
                : bookRepository.findById(form.getId())
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách cần cập nhật."));
        BookCreationHistoryService.Snapshot before = creating ? null : bookCreationHistoryService.capture(book);

        String maSach = form.getMaSach() == null ? "" : form.getMaSach().trim().toUpperCase();
        if (maSach.isBlank()) {
            throw new BusinessException("Mã sách không được để trống.");
        }
        bookRepository.findByMaSach(maSach).ifPresent(existing -> {
            if (!existing.getId().equals(book.getId())) {
                throw new BusinessException("Mã sách " + maSach + " đã tồn tại.");
            }
        });

        Category category = categoryRepository.findById(form.getTheLoaiId())
                .orElseThrow(() -> new BusinessException("Thể loại không hợp lệ."));

        book.setMaSach(maSach);
        book.setTenSach(form.getTenSach().trim());
        book.setTacGia(form.getTacGia());
        book.setNhaXuatBan(form.getNhaXuatBan());
        book.setNamXuatBan(form.getNamXuatBan());
        book.setTheLoai(category);
        book.setGiaBia(MoneyUtils.vnd(form.getGiaBia()));
        book.setGiaBanEbook(form.getGiaBanEbook() == null ? null : MoneyUtils.vnd(form.getGiaBanEbook()));
        book.setMoTa(form.getMoTa());
        book.setSoTrang(form.getSoTrang());
        book.setChoThue(form.isChoThue());
        book.setTrangThai(form.getTrangThai() == null ? BookStatus.ACTIVE : form.getTrangThai());

        int tong = Math.max(0, form.getSoLuongTong());
        int con = Math.max(0, Math.min(form.getSoLuongCon(), tong));
        book.setSoLuongTong(tong);
        book.setSoLuongCon(con);

        if (form.getHinhAnhFile() != null && !form.getHinhAnhFile().isEmpty()) {
            String oldImage = book.getHinhAnh();
            String image = fileStorageService.saveImage(form.getHinhAnhFile());
            book.setHinhAnh(image);
            if (oldImage != null && oldImage.startsWith("/uploads/")) {
                fileStorageService.deleteQuietly(oldImage.replace("/uploads/", ""));
            }
        } else if (form.getHinhAnh() != null && !form.getHinhAnh().isBlank()) {
            book.setHinhAnh(form.getHinhAnh().trim());
        }

        if (form.getEbookFile() != null && !form.getEbookFile().isEmpty()) {
            String oldFile = book.getFileEbook();
            String stored = fileStorageService.savePdf(form.getEbookFile(), maSach);
            book.setFileEbook(stored);
            book.setSoTrang(pdfService.countPages(fileStorageService.pathOf(stored)));
            book.setCoEbook(true);
            if (book.getId() != null) {
                pdfService.clearCache(book.getId());
            }
            if (oldFile != null && !oldFile.isBlank() && !oldFile.equals(stored)) {
                fileStorageService.deleteQuietly(oldFile);
            }
        } else if (form.isCoEbook() && (book.getFileEbook() == null || book.getFileEbook().isBlank())) {
            book.setCoEbook(true);
            if (book.getSoTrang() == null || book.getSoTrang() <= 0) {
                book.setSoTrang(10);
            }
        } else {
            book.setCoEbook(form.isCoEbook());
        }

        if (book.getHinhAnh() == null || book.getHinhAnh().isBlank()) {
            book.setHinhAnh("/images/sach/000001.jpg");
        }
        Book saved = bookRepository.save(book);
        if (creating) {
            bookCreationHistoryService.recordCreate(saved, creator, BookCreationMethod.FORM);
        } else {
            bookCreationHistoryService.recordUpdate(before, saved, creator, BookCreationMethod.FORM);
        }
        return saved;
    }

    @Transactional
    public Book uploadEbook(Long id, MultipartFile file) {
        return uploadEbook(id, file, null);
    }

    @Transactional
    public Book uploadEbook(Long id, MultipartFile file, User actor) {
        Book book = get(id);
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn file PDF.");
        }
        BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
        String oldFile = book.getFileEbook();
        String stored = fileStorageService.savePdf(file, book.getMaSach());
        Path path = fileStorageService.pathOf(stored);
        book.setFileEbook(stored);
        book.setSoTrang(pdfService.countPages(path));
        book.setCoEbook(true);
        pdfService.clearCache(book.getId());
        if (oldFile != null && !oldFile.isBlank() && !oldFile.equals(stored)) {
            fileStorageService.deleteQuietly(oldFile);
        }
        Book saved = bookRepository.save(book);
        bookCreationHistoryService.recordUpdate(before, saved, actor, BookCreationMethod.EBOOK_UPLOAD);
        return saved;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void delete(Long id) {
        delete(id, null);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void delete(Long id, User actor) {
        Book book = get(id);
        boolean hasRentalOrders = orderItemRepository.countBySachId(id) > 0;
        boolean hasEbookOrders = ebookOrderRepository.countBySachId(id) > 0;
        if (hasRentalOrders || hasEbookOrders) {
            BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
            book.setTrangThai(BookStatus.HIDDEN);
            book.setChoThue(false);
            Book saved = bookRepository.save(book);
            bookCreationHistoryService.recordUpdate(before, saved, actor, BookCreationMethod.VISIBILITY);
            throw new BusinessException("Sách đã phát sinh đơn thuê hoặc đơn Ebook nên chỉ được tạm ẩn, không thể xóa vĩnh viễn.");
        }
        cartItemRepository.deleteBySachId(id);
        favoriteRepository.deleteBySachId(id);
        reviewRepository.deleteBySachId(id);
        ebookAccessRepository.deleteBySachId(id);
        bookCreationHistoryService.recordDelete(book, actor);
        bookRepository.delete(book);
    }

    @Transactional
    public void toggleStatus(Long id) {
        toggleStatus(id, null);
    }

    @Transactional
    public void toggleStatus(Long id, User actor) {
        Book book = get(id);
        BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
        book.setTrangThai(book.getTrangThai() == BookStatus.ACTIVE ? BookStatus.HIDDEN : BookStatus.ACTIVE);
        Book saved = bookRepository.save(book);
        bookCreationHistoryService.recordUpdate(before, saved, actor, BookCreationMethod.VISIBILITY);
    }

    @Transactional
    public void refreshRating(Long bookId) {
        Book book = bookRepository.findById(bookId).orElse(null);
        if (book == null) {
            return;
        }
        BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
        Double avg = reviewRepository.avgSao(bookId);
        book.setDiemTrungBinh(avg == null ? 0 : Math.round(avg * 10.0) / 10.0);
        book.setSoDanhGia((int) reviewRepository.countBySachIdAndHienThiTrue(bookId));
        Book saved = bookRepository.save(book);
        bookCreationHistoryService.recordUpdate(before, saved, null, BookCreationMethod.REVIEW);
    }

    public BookForm toForm(Book book) {
        BookForm form = new BookForm();
        form.setId(book.getId());
        form.setMaSach(book.getMaSach());
        form.setTenSach(book.getTenSach());
        form.setTacGia(book.getTacGia());
        form.setNhaXuatBan(book.getNhaXuatBan());
        form.setNamXuatBan(book.getNamXuatBan());
        form.setTheLoaiId(book.getTheLoai() == null ? null : book.getTheLoai().getId());
        form.setSoLuongTong(book.getSoLuongTong());
        form.setSoLuongCon(book.getSoLuongCon());
        form.setGiaBia(book.getGiaBia());
        form.setGiaBanEbook(book.getGiaBanEbook());
        form.setHinhAnh(book.getHinhAnh());
        form.setMoTa(book.getMoTa());
        form.setSoTrang(book.getSoTrang());
        form.setCoEbook(book.isCoEbook());
        form.setChoThue(book.isChoThue());
        form.setTrangThai(book.getTrangThai());
        return form;
    }

    public long countAll() {
        return bookRepository.count();
    }

    public String suggestNextMaSach() {
        long seq = countAll() + 1;
        String code;
        do {
            code = String.format("SACH%04d", seq++);
        } while (bookRepository.existsByMaSach(code));
        return code;
    }

    public java.util.List<Book> findAll() {
        return bookRepository.findAll(org.springframework.data.domain.Sort.by("tenSach"));
    }

    public long countActive() {
        return bookRepository.countByTrangThai(BookStatus.ACTIVE);
    }

    public long countEbooks() {
        return bookRepository.countByCoEbookTrue();
    }

    public long totalStock() {
        return bookRepository.sumSoLuongTong();
    }

    public long availableStock() {
        return bookRepository.sumSoLuongCon();
    }

    public BigDecimal stockValue() {
        return MoneyUtils.vnd(bookRepository.sumGiaTriKho());
    }

    @Transactional(readOnly = true)
    public List<String> socketBooks() {
        return bookRepository.findAll(Sort.by(Sort.Direction.ASC, "maSach")).stream()
                .map(book -> "BOOK|" + book.getId() + "|" + book.getMaSach() + "|" + book.getTenSach()
                        + "|" + book.getSoLuongCon() + "|" + book.getSoLuongTong()
                        + "|" + book.getTrangThai().name())
                .toList();
    }

    @Transactional
    public String socketSetStock(String maSach, int newAvailable) {
        Book locked = bookRepository.findByMaSachForUpdate(maSach == null ? "" : maSach.trim().toUpperCase())
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách có mã " + maSach + "."));
        BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(locked);
        int borrowed = Math.max(0, locked.getSoLuongTong() - locked.getSoLuongCon());
        int available = Math.max(0, newAvailable);
        locked.setSoLuongTong(available + borrowed);
        locked.setSoLuongCon(available);
        Book saved = bookRepository.save(locked);
        bookCreationHistoryService.recordUpdate(before, saved, null, BookCreationMethod.SOCKET);
        return "OK|" + locked.getMaSach() + "|" + locked.getTenSach() + "|" + locked.getSoLuongCon()
                + "|" + locked.getSoLuongTong();
    }

    @Transactional
    public String socketBorrowOne(String maSach) {
        Book locked = bookRepository.findByMaSachForUpdate(maSach == null ? "" : maSach.trim().toUpperCase())
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách có mã " + maSach + "."));
        if (locked.getSoLuongCon() <= 0) {
            return "ERR|Hết sách trong kho (" + locked.getMaSach() + " còn 0 bản)";
        }
        BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(locked);
        locked.setSoLuongCon(locked.getSoLuongCon() - 1);
        Book saved = bookRepository.save(locked);
        bookCreationHistoryService.recordUpdate(before, saved, null, BookCreationMethod.SOCKET);
        return "OK|" + locked.getMaSach() + "|" + locked.getTenSach() + "|" + locked.getSoLuongCon()
                + "|" + locked.getSoLuongTong();
    }

    public String defaultEbookPrice(Book book) {
        if (book == null) {
            return "0";
        }
        BigDecimal base = book.getGiaBanEbook() == null
                ? book.getGiaBia().multiply(BigDecimal.valueOf(0.4)) : book.getGiaBanEbook();
        return MoneyUtils.vnd(base).toPlainString();
    }
}
