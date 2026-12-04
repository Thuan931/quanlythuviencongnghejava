package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.EbookAccess;
import com.example.quanlythuvien.entity.EbookOrder;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.EbookOrderStatus;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.EbookAccessRepository;
import com.example.quanlythuvien.repository.EbookOrderRepository;
import com.example.quanlythuvien.util.CodeGenerator;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EbookService {

    private final EbookOrderRepository ebookOrderRepository;
    private final EbookAccessRepository ebookAccessRepository;
    private final BookRepository bookRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final FileStorageService fileStorageService;
    private final SettingService settingService;
    private final PdfService pdfService;

    public Page<Book> store(Pageable pageable) {
        return bookRepository.findByTrangThaiAndCoEbookTrue(com.example.quanlythuvien.enums.BookStatus.ACTIVE, pageable);
    }

    public List<Book> storeList() {
        return bookRepository.findByTrangThaiAndCoEbookTrueOrderByNgayTaoDesc(com.example.quanlythuvien.enums.BookStatus.ACTIVE);
    }

    public boolean hasAccess(User user, Book book) {
        return user != null && book != null
                && ebookAccessRepository.existsByNguoiDungIdAndSachId(user.getId(), book.getId());
    }

    public EbookAccess getAccess(User user, Book book) {
        return ebookAccessRepository.findByNguoiDungIdAndSachId(user.getId(), book.getId()).orElse(null);
    }

    public List<EbookAccess> myShelf(User user) {
        return ebookAccessRepository.findShelf(user.getId());
    }

    public EbookOrder getOrder(Long id) {
        return ebookOrderRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn sách điện tử."));
    }

    public EbookOrder getOrderForUser(Long id, User user) {
        EbookOrder order = getOrder(id);
        if (!order.getNguoiDung().getId().equals(user.getId())
                && user.getVaiTro() != com.example.quanlythuvien.enums.Role.ADMIN
                && user.getVaiTro() != com.example.quanlythuvien.enums.Role.STAFF) {
            throw new BusinessException("Bạn không có quyền xem đơn này.");
        }
        return order;
    }

    public EbookOrder findByMaDon(String maDon) {
        return ebookOrderRepository.findByMaDon(maDon)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn sách điện tử."));
    }

    @Transactional
    public EbookOrder buy(User user, Long bookId, PaymentMethod paymentMethod) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách."));
        if (!canPreview(book)) {
            throw new BusinessException("Sách này chưa có bản điện tử.");
        }
        if (ebookAccessRepository.existsByNguoiDungIdAndSachId(user.getId(), book.getId())) {
            throw new BusinessException("Bạn đã sở hữu cuốn sách điện tử này.");
        }
        BigDecimal price = MoneyUtils.vnd(book.getGiaBanEbook() == null
                ? book.getGiaBia().multiply(BigDecimal.valueOf(0.4)) : book.getGiaBanEbook());

        EbookOrder order = new EbookOrder();
        order.setMaDon(nextEbookCode());
        order.setNguoiDung(user);
        order.setSach(book);
        order.setGia(price);
        order.setPhuongThucThanhToan(paymentMethod);

        if (paymentMethod == PaymentMethod.WALLET) {
            walletService.thanhToanEbook(user, price, order.getMaDon());
            order.setTrangThai(EbookOrderStatus.PAID);
            order.setNgayThanhToan(LocalDateTime.now());
            ebookOrderRepository.save(order);
            createAccess(user, book, order);
            notificationService.tao(user, "Mua sách điện tử thành công",
                    "Bạn đã sở hữu \"" + book.getTenSach() + "\". Mở tủ sách điện tử để đọc ngay.",
                    NotificationType.EBOOK, "/ebook/doc/" + book.getId());
        } else {
            order.setTrangThai(EbookOrderStatus.PENDING_PAYMENT);
            ebookOrderRepository.save(order);
            notificationService.tao(user, "Đơn sách điện tử " + order.getMaDon() + " đã tạo",
                    "Vui lòng chuyển khoản " + String.format("%,.0f ₫", price.doubleValue()).replace(',', '.')
                            + " để nhận quyền đọc sách.",
                    NotificationType.EBOOK, "/ebook/thanh-toan/" + order.getId());
        }
        return order;
    }

    @Transactional
    public EbookOrder markPaid(Long orderId, String actor) {
        EbookOrder order = ebookOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn sách điện tử."));
        if (order.getTrangThai() == EbookOrderStatus.PAID) {
            return order;
        }
        if (order.getTrangThai() != EbookOrderStatus.PENDING_PAYMENT) {
            throw new BusinessException("Đơn này không ở trạng thái chờ thanh toán.");
        }
        order.setTrangThai(EbookOrderStatus.PAID);
        order.setNgayThanhToan(LocalDateTime.now());
        order.setKhachBaoDaChuyen(false);
        ebookOrderRepository.save(order);
        createAccess(order.getNguoiDung(), order.getSach(), order);
        notificationService.tao(order.getNguoiDung(), "Thanh toán sách điện tử thành công",
                "Bạn đã có quyền đọc \"" + order.getSach().getTenSach() + "\".",
                NotificationType.EBOOK, "/ebook/doc/" + order.getSach().getId());
        return order;
    }

    @Transactional
    public void customerReported(Long orderId, User user) {
        EbookOrder order = getOrderForUser(orderId, user);
        if (order.getTrangThai() != EbookOrderStatus.PENDING_PAYMENT) {
            throw new BusinessException("Đơn này không còn chờ thanh toán.");
        }
        order.setKhachBaoDaChuyen(true);
        ebookOrderRepository.save(order);
        notificationService.thongBaoAdmin("Khách báo đã chuyển khoản mua ebook",
                "Đơn " + order.getMaDon() + " của " + user.getHoTen() + " đang chờ xác nhận.",
                NotificationType.PAYMENT, "/admin/ebook");
    }

    @Transactional
    public EbookOrder cancel(Long orderId, User actor) {
        EbookOrder order = ebookOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn sách điện tử."));
        if (order.getTrangThai() != EbookOrderStatus.PENDING_PAYMENT) {
            throw new BusinessException("Chỉ hủy được đơn chưa thanh toán.");
        }
        order.setTrangThai(EbookOrderStatus.CANCELLED);
        ebookOrderRepository.save(order);
        return order;
    }

    @Transactional
    public void saveProgress(User user, Long bookId, int page) {
        EbookAccess access = ebookAccessRepository.findByNguoiDungIdAndSachId(user.getId(), bookId)
                .orElseThrow(() -> new BusinessException("Bạn chưa sở hữu sách điện tử này."));
        int total = access.getTongTrang() > 0 ? access.getTongTrang()
                : (access.getSach().getSoTrang() == null ? 1 : access.getSach().getSoTrang());
        int safePage = Math.max(1, Math.min(page, total));
        access.setTrangDangDoc(safePage);
        access.setTongTrang(total);
        access.setLanDocCuoi(LocalDateTime.now());
        access.setDaDocXong(safePage >= total);
        ebookAccessRepository.save(access);
    }

    public boolean canPreview(Book book) {
        if (book == null || !book.isCoEbook()) {
            return false;
        }
        return (book.getFileEbook() != null && fileStorageService.exists(book.getFileEbook()))
                || settingService.getBoolean(SettingsKeys.DEMO_MODE, true);
    }

    public int getTotalPages(Book book) {
        if (book == null) {
            return 0;
        }
        if (book.getFileEbook() != null && fileStorageService.exists(book.getFileEbook())) {
            int pages = book.getSoTrang() != null && book.getSoTrang() > 0
                    ? book.getSoTrang()
                    : pdfService.countPages(fileStorageService.pathOf(book.getFileEbook()));
            return Math.max(1, pages);
        }
        return book.getSoTrang() != null && book.getSoTrang() > 0 ? Math.min(book.getSoTrang(), 12) : 8;
    }

    public boolean canReadPage(User user, Book book, int page) {
        if (page >= 1 && page <= 3 && canPreview(book)) {
            return true;
        }
        return hasAccess(user, book) && canPreview(book);
    }

    public Page<EbookOrder> listForUser(User user, Pageable pageable) {
        return ebookOrderRepository.findByNguoiDungIdOrderByNgayTaoDesc(user.getId(), pageable);
    }

    public Page<EbookOrder> listAdmin(EbookOrderStatus status, Pageable pageable) {
        return status == null ? ebookOrderRepository.findAllByOrderByNgayTaoDesc(pageable)
                : ebookOrderRepository.findByTrangThaiOrderByNgayTaoDesc(status, pageable);
    }

    public long countSales() {
        return ebookAccessRepository.countAllAccess();
    }

    public long countPendingOrders() {
        return ebookOrderRepository.countByTrangThai(EbookOrderStatus.PENDING_PAYMENT);
    }

    public List<EbookOrder> findPendingOlderThan(int minutes) {
        return ebookOrderRepository.findPendingOlderThan(EbookOrderStatus.PENDING_PAYMENT,
                LocalDateTime.now().minusMinutes(Math.max(1, minutes)));
    }

    private void createAccess(User user, Book book, EbookOrder order) {
        if (ebookAccessRepository.existsByNguoiDungIdAndSachId(user.getId(), book.getId())) {
            return;
        }
        EbookAccess access = new EbookAccess();
        access.setNguoiDung(user);
        access.setSach(book);
        access.setDonEbook(order);
        access.setTrangDangDoc(1);
        access.setTongTrang(book.getSoTrang() == null ? 1 : book.getSoTrang());
        access.setLanDocCuoi(LocalDateTime.now());
        ebookAccessRepository.save(access);
    }

    private String nextEbookCode() {
        String code;
        int guard = 0;
        do {
            code = CodeGenerator.ebookCode();
            guard++;
        } while (ebookOrderRepository.findByMaDon(code).isPresent() && guard < 20);
        return code;
    }
}
