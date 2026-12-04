package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.CheckoutForm;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.CartItem;
import com.example.quanlythuvien.entity.OrderStatusHistory;
import com.example.quanlythuvien.entity.RentalOrder;
import com.example.quanlythuvien.entity.RentalOrderItem;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.ItemCondition;
import com.example.quanlythuvien.enums.BookCreationMethod;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.OrderType;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.enums.PaymentStatus;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.enums.WalletTxType;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.CartItemRepository;
import com.example.quanlythuvien.repository.EbookAccessRepository;
import com.example.quanlythuvien.repository.RentalOrderItemRepository;
import com.example.quanlythuvien.repository.RentalOrderRepository;
import com.example.quanlythuvien.util.CodeGenerator;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final RentalOrderRepository orderRepository;
    private final RentalOrderItemRepository itemRepository;
    private final BookRepository bookRepository;
    private final CartItemRepository cartItemRepository;
    private final EbookAccessRepository ebookAccessRepository;
    private final WalletService walletService;
    private final PricingService pricingService;
    private final NotificationService notificationService;
    private final SettingService settingService;
    private final BookCreationHistoryService bookCreationHistoryService;

    @Transactional
    public RentalOrder createOrder(User user, CheckoutForm form) {
        List<CartItem> cart = cartItemRepository.findByNguoiDungIdOrderByNgayTaoDesc(user.getId());
        if (cart.isEmpty()) {
            throw new BusinessException("Giỏ hàng đang trống. Vui lòng chọn sách trước khi thanh toán.");
        }
        int maxDays = pricingService.getMaxRentalDays();
        if (form.getSoNgayThue() < 1 || form.getSoNgayThue() > maxDays) {
            throw new BusinessException("Thời hạn thuê phải từ 1 đến " + maxDays + " ngày.");
        }
        int days = form.getSoNgayThue();
        boolean cod = form.isThanhToanKhiNhanHang();
        BigDecimal shipping = pricingService.calcShipping(form.getPhuongThucVanChuyen());

        RentalOrder order = new RentalOrder();
        order.setMaDon(nextOrderCode());
        order.setNguoiDung(user);
        order.setNguoiNhan(form.getNguoiNhan().trim());
        order.setSoDienThoai(form.getSoDienThoai().trim());
        order.setDiaChiGiao(form.getDiaChiGiao().trim());
        order.setGhiChu(form.getGhiChu());
        order.setPhuongThucThanhToan(form.getPhuongThucThanhToan());
        order.setPhuongThucVanChuyen(form.getPhuongThucVanChuyen());
        order.setPhiVanChuyen(shipping);
        order.setThanhToanVanChuyenKhiNhanHang(cod);
        order.setSoNgayThue(days);
        order.setLoaiDon(form.getLoaiDon() != null ? form.getLoaiDon() : OrderType.RENTAL);
        boolean isPurchase = order.getLoaiDon() == OrderType.PURCHASE;

        BigDecimal tongThue = BigDecimal.ZERO;
        BigDecimal tongCoc = BigDecimal.ZERO;
        for (CartItem cartItem : cart) {
            Book book = bookRepository.findByIdForUpdate(cartItem.getSach().getId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy sách trong giỏ."));
            if (!book.isChoThue() || book.getTrangThai() != com.example.quanlythuvien.enums.BookStatus.ACTIVE) {
                throw new BusinessException("Sách \"" + book.getTenSach() + "\" hiện không cho thuê.");
            }
            int quantity = Math.max(1, cartItem.getSoLuong());
            if (book.getSoLuongCon() < quantity) {
                throw new BusinessException("Sách \"" + book.getTenSach() + "\" chỉ còn "
                        + book.getSoLuongCon() + " bản. Vui lòng cập nhật giỏ hàng.");
            }
            BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
            book.setSoLuongCon(book.getSoLuongCon() - quantity);
            Book saved = bookRepository.save(book);
            bookCreationHistoryService.recordUpdate(before, saved, user, BookCreationMethod.ORDER);

            BigDecimal phiThue = isPurchase
                    ? book.getGiaBia().multiply(BigDecimal.valueOf(quantity))
                    : pricingService.calcRentalFee(book, days, quantity);
            BigDecimal tienCoc = isPurchase ? BigDecimal.ZERO : pricingService.calcDeposit(book, quantity);
            tongThue = tongThue.add(phiThue);
            tongCoc = tongCoc.add(tienCoc);

            RentalOrderItem item = new RentalOrderItem();
            item.setDonThue(order);
            item.setSach(book);
            item.setSoLuong(quantity);
            item.setGiaBia(book.getGiaBia());
            item.setPhiThue(phiThue);
            item.setTienCoc(tienCoc);
            order.getChiTiet().add(item);
        }

        BigDecimal shippingPaid = cod ? BigDecimal.ZERO : shipping;
        order.setTongTienThue(MoneyUtils.vnd(tongThue));
        order.setTongTienCoc(MoneyUtils.vnd(tongCoc));
        order.setTongThanhToan(MoneyUtils.vnd(tongThue.add(tongCoc).add(shippingPaid)));

        if (form.getPhuongThucThanhToan() == PaymentMethod.WALLET) {
            walletService.thanhToanDonThue(user, order.getTongTienThue(), shippingPaid, order.getTongTienCoc(),
                    order.getMaDon());
            order.setTrangThaiThanhToan(PaymentStatus.PAID);
            order.setTrangThai(OrderStatus.PAID);
            order.setCocDaThu(true);
            order.setCocTrongVi(true);
            order.setNgayThanhToan(LocalDateTime.now());
            addHistory(order, OrderStatus.PAID, "Đặt đơn và thanh toán bằng ví BookNest", user.getHoTen());
        } else {
            order.setTrangThaiThanhToan(PaymentStatus.UNPAID);
            order.setTrangThai(OrderStatus.PENDING_PAYMENT);
            order.setCocDaThu(false);
            order.setCocTrongVi(false);
            addHistory(order, OrderStatus.PENDING_PAYMENT,
                    "Tạo đơn, chờ khách chuyển khoản VietQR", user.getHoTen());
        }

        orderRepository.save(order);
        // Chỉ xóa giỏ hàng khi đơn đã thanh toán. Đơn chờ thanh toán (VietQR/VNPay)
        // vẫn giữ sách trong giỏ để khách không bị mất sản phẩm khi chưa trả tiền.
        if (order.getTrangThai() != OrderStatus.PENDING_PAYMENT) {
            cartItemRepository.deleteAll(cart);
        }

        if (order.getTrangThai() == OrderStatus.PENDING_PAYMENT) {
            notificationService.tao(user, "Đơn thuê " + order.getMaDon() + " đã được tạo",
                    "Vui lòng chuyển khoản " + formatMoney(order.getTongThanhToan())
                            + " theo mã QR để hoàn tất đơn. Đơn sẽ tự hủy sau "
                            + settingService.getInt(SettingsKeys.PAYMENT_TIMEOUT_MINUTES, 30) + " phút nếu chưa thanh toán.",
                    NotificationType.ORDER, "/thanh-toan/qr/" + order.getId());
        } else {
            notificationService.tao(user, "Thanh toán đơn " + order.getMaDon() + " thành công",
                    "BookNest đã nhận thanh toán. Nhân viên sẽ xác nhận và đóng gói sách để giao tới bạn.",
                    NotificationType.PAYMENT, "/don-thue/" + order.getId());
        }
        notificationService.thongBaoAdmin("Đơn thuê mới " + order.getMaDon(),
                user.getHoTen() + " vừa đặt " + order.getTongSoLuongSach() + " cuốn sách. Giá trị đơn: "
                        + formatMoney(order.getTongThanhToan()) + ".",
                NotificationType.ORDER, "/admin/don-thue/" + order.getId());
        return order;
    }

    public RentalOrder getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn thuê."));
    }

    public RentalOrder getOrderForUser(Long id, User user) {
        RentalOrder order = getOrder(id);
        if (!order.getNguoiDung().getId().equals(user.getId())
                && user.getVaiTro() != Role.ADMIN && user.getVaiTro() != Role.STAFF) {
            throw new BusinessException("Bạn không có quyền xem đơn này.");
        }
        return order;
    }

    public Page<RentalOrder> listForUser(User user, OrderStatus status, Pageable pageable) {
        if (status == null) {
            return orderRepository.findByNguoiDungIdOrderByNgayTaoDesc(user.getId(), pageable);
        }
        return orderRepository.findByNguoiDungIdAndTrangThaiOrderByNgayTaoDesc(user.getId(), status, pageable);
    }

    public Page<RentalOrder> listAdmin(String keyword, OrderStatus status, PaymentStatus paymentStatus,
                                       Pageable pageable) {
        return orderRepository.searchAdmin(keyword == null || keyword.isBlank() ? null : keyword.trim(),
                status, paymentStatus, pageable);
    }

    public List<RentalOrder> recent(int limit) {
        return orderRepository.findRecent(Pageable.ofSize(limit));
    }

    @Transactional
    public RentalOrder markPaid(Long orderId, String actor) {
        RentalOrder order = lockOrder(orderId);
        if (order.getTrangThaiThanhToan() == PaymentStatus.PAID) {
            return order;
        }
        if (order.getTrangThai() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException("Đơn này không ở trạng thái chờ thanh toán.");
        }
        order.setTrangThaiThanhToan(PaymentStatus.PAID);
        order.setTrangThai(OrderStatus.PAID);
        order.setCocDaThu(true);
        order.setCocTrongVi(false);
        order.setKhachBaoDaChuyen(false);
        order.setNgayThanhToan(LocalDateTime.now());
        addHistory(order, OrderStatus.PAID, "Đã nhận thanh toán chuyển khoản", actor);
        orderRepository.save(order);
        removePaidItemsFromCart(order);
        notificationService.tao(order.getNguoiDung(), "Thanh toán đơn " + order.getMaDon() + " thành công",
                "BookNest đã nhận được " + formatMoney(order.getTongThanhToan())
                        + ". Nhân viên sẽ xác nhận đơn và giao sách tới bạn.",
                NotificationType.PAYMENT, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public void customerReported(Long orderId, User user) {
        RentalOrder order = getOrderForUser(orderId, user);
        if (order.getTrangThai() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException("Đơn này không còn chờ thanh toán.");
        }
        order.setKhachBaoDaChuyen(true);
        orderRepository.save(order);
        notificationService.thongBaoAdmin("Khách báo đã chuyển khoản " + order.getMaDon(),
                "Khách " + order.getNguoiDung().getHoTen() + " báo đã chuyển khoản. Vui lòng kiểm tra và xác nhận.",
                NotificationType.PAYMENT, "/admin/don-thue/" + order.getId());
    }

    @Transactional
    public RentalOrder confirm(Long orderId, User staff) {
        RentalOrder order = lockOrder(orderId);
        if (order.getTrangThai() != OrderStatus.PAID) {
            throw new BusinessException("Chỉ xác nhận được đơn đã thanh toán.");
        }
        order.setTrangThai(OrderStatus.CONFIRMED);
        order.setNgayXacNhan(LocalDateTime.now());
        order.setNhanVienXuLy(staff);
        addHistory(order, OrderStatus.CONFIRMED, "Nhân viên xác nhận đơn", staff.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Đơn " + order.getMaDon() + " đã được xác nhận",
                "BookNest đang chuẩn bị sách cho bạn. Bạn sẽ nhận được thông báo khi đơn được giao.",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder pack(Long orderId, User staff) {
        RentalOrder order = lockOrder(orderId);
        if (order.getTrangThai() != OrderStatus.CONFIRMED) {
            throw new BusinessException("Chỉ đóng gói được đơn đã xác nhận.");
        }
        order.setTrangThai(OrderStatus.PACKING);
        order.setNgayDongGoi(LocalDateTime.now());
        order.setNhanVienXuLy(staff);
        addHistory(order, OrderStatus.PACKING, "Đang đóng gói sách", staff.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Đơn " + order.getMaDon() + " đang được đóng gói",
                "Sách của bạn đang được kiểm tra và đóng gói cẩn thận.",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder ship(Long orderId, User staff, String maVanDon) {
        RentalOrder order = lockOrder(orderId);
        if (order.getTrangThai() != OrderStatus.PACKING) {
            throw new BusinessException("Chỉ giao được đơn đang đóng gói.");
        }
        order.setTrangThai(OrderStatus.SHIPPING);
        order.setMaVanDon(maVanDon == null || maVanDon.isBlank()
                ? "BN" + CodeGenerator.randomPart(8) : maVanDon.trim());
        order.setNhanVienXuLy(staff);
        addHistory(order, OrderStatus.SHIPPING, "Giao cho đơn vị vận chuyển. Mã vận đơn: " + order.getMaVanDon(),
                staff.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Đơn " + order.getMaDon() + " đang trên đường giao",
                "Mã vận đơn: " + order.getMaVanDon() + ". Vui lòng chú ý điện thoại để nhận sách.",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder deliver(Long orderId, User staff) {
        RentalOrder order = lockOrder(orderId);
        if (order.getTrangThai() != OrderStatus.SHIPPING) {
            throw new BusinessException("Chỉ xác nhận đã giao được đơn đang giao.");
        }
        LocalDateTime now = LocalDateTime.now();
        order.setTrangThai(OrderStatus.DELIVERED);
        order.setNgayGiao(now);
        if (!order.isMuaSach()) {
            order.setNgayHenTra(now.plusDays(order.getSoNgayThue()));
        }
        order.setNhanVienXuLy(staff);
        if (order.isThanhToanVanChuyenKhiNhanHang()) {
            order.setDaThuPhiVanChuyenCod(true);
        }
        for (RentalOrderItem item : order.getChiTiet()) {
            Book book = bookRepository.findByIdForUpdate(item.getSach().getId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy sách."));
            BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
            book.setLuotThue(book.getLuotThue() + item.getSoLuong());
            if (order.isMuaSach()) {
                book.setSoLuongTong(Math.max(0, book.getSoLuongTong() - item.getSoLuong()));
            }
            Book saved = bookRepository.save(book);
            bookCreationHistoryService.recordUpdate(before, saved, staff, BookCreationMethod.ORDER);
        }
        addHistory(order, OrderStatus.DELIVERED, "Đã giao sách. Hạn trả: " + order.getNgayHenTraDate(), staff.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Sách đã được giao - Đơn " + order.getMaDon(),
                "Hạn trả sách của bạn là " + order.getNgayHenTraDate() + ". Bạn có thể yêu cầu thu hồi sách tại nhà khi cần trả.",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder cancel(Long orderId, User actor, String reason) {
        RentalOrder order = lockOrder(orderId);
        if (!order.isCoTheHuy()) {
            throw new BusinessException("Đơn này không thể hủy ở trạng thái hiện tại. Vui lòng liên hệ nhân viên.");
        }
        for (RentalOrderItem item : order.getChiTiet()) {
            Book book = bookRepository.findByIdForUpdate(item.getSach().getId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy sách."));
            BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
            book.setSoLuongCon(Math.min(book.getSoLuongTong(), book.getSoLuongCon() + item.getSoLuong()));
            Book saved = bookRepository.save(book);
            bookCreationHistoryService.recordUpdate(before, saved, actor, BookCreationMethod.ORDER);
        }
        if (order.getTrangThaiThanhToan() == PaymentStatus.PAID) {
            BigDecimal shippingPaid = order.isThanhToanVanChuyenKhiNhanHang()
                    ? BigDecimal.ZERO : order.getPhiVanChuyen();
            BigDecimal refund = order.getTongTienThue().add(shippingPaid);
            if (!order.isCocTrongVi()) {
                refund = refund.add(order.getTongTienCoc());
            }
            if (refund.compareTo(BigDecimal.ZERO) > 0) {
                walletService.credit(order.getNguoiDung(), MoneyUtils.vnd(refund), WalletTxType.REFUND,
                        order.getMaDon(), "Hoàn tiền hủy đơn " + order.getMaDon());
            }
            order.setTrangThaiThanhToan(PaymentStatus.REFUNDED);
        }
        order.setTrangThai(OrderStatus.CANCELLED);
        order.setLyDoHuy(reason == null || reason.isBlank() ? "Hủy bởi người dùng" : reason.trim());
        addHistory(order, OrderStatus.CANCELLED, order.getLyDoHuy(), actor == null ? "Hệ thống" : actor.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Đơn " + order.getMaDon() + " đã hủy",
                "Đơn thuê đã được hủy. Tiền cọc và các khoản đã thanh toán sẽ được hoàn về ví BookNest.",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder requestReturn(Long orderId, User user, String diaChiTra, String ghiChu) {
        RentalOrder order = getOrderForUser(orderId, user);
        if (order.getTrangThai() != OrderStatus.DELIVERED) {
            throw new BusinessException("Chỉ yêu cầu trả sách khi đơn đang thuê.");
        }
        if (order.isMuaSach()) {
            throw new BusinessException("Đơn mua sách không cần trả lại.");
        }
        order.setTrangThai(OrderStatus.RETURN_REQUESTED);
        order.setNgayYeuCauTra(LocalDateTime.now());
        order.setDiaChiTra(diaChiTra);
        order.setGhiChuNoiBo(appendNote(order.getGhiChuNoiBo(), "Yêu cầu trả sách: " + ghiChu));
        addHistory(order, OrderStatus.RETURN_REQUESTED,
                "Khách yêu cầu thu hồi sách tại nhà. Địa chỉ: " + diaChiTra, user.getHoTen());
        orderRepository.save(order);
        notificationService.tao(user, "Đã nhận yêu cầu trả sách - " + order.getMaDon(),
                "BookNest sẽ cử nhân viên đến thu hồi sách tại địa chỉ " + diaChiTra + ".",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        notificationService.thongBaoAdmin("Yêu cầu trả sách " + order.getMaDon(),
                "Khách " + user.getHoTen() + " yêu cầu thu hồi sách. Địa chỉ: " + diaChiTra,
                NotificationType.ORDER, "/admin/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder startReturn(Long orderId, User staff, String maVanDonTra) {
        RentalOrder order = lockOrder(orderId);
        if (order.getTrangThai() != OrderStatus.RETURN_REQUESTED) {
            throw new BusinessException("Đơn chưa có yêu cầu trả sách.");
        }
        order.setTrangThai(OrderStatus.RETURNING);
        order.setMaVanDonTra(maVanDonTra == null || maVanDonTra.isBlank()
                ? "RT" + CodeGenerator.randomPart(8) : maVanDonTra.trim());
        order.setNhanVienXuLy(staff);
        addHistory(order, OrderStatus.RETURNING, "Bắt đầu thu hồi sách. Mã vận đơn trả: " + order.getMaVanDonTra(),
                staff.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Đang thu hồi sách - " + order.getMaDon(),
                "Nhân viên BookNest đang đến thu hồi sách tại địa chỉ " + order.getDiaChiTra() + ".",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder completeReturn(Long orderId, User staff, Map<Long, ItemCondition> conditions,
                                      Map<Long, BigDecimal> penalties, String note) {
        RentalOrder order = lockOrder(orderId);
        if (order.getTrangThai() != OrderStatus.RETURNING && order.getTrangThai() != OrderStatus.RETURN_REQUESTED) {
            throw new BusinessException("Đơn này không ở trạng thái chờ nhận lại sách.");
        }
        LocalDateTime now = LocalDateTime.now();
        BigDecimal itemPenalty = BigDecimal.ZERO;
        for (RentalOrderItem item : order.getChiTiet()) {
            ItemCondition condition = conditions == null ? null : conditions.get(item.getId());
            if (condition == null || condition == ItemCondition.CHUA_TRA) {
                condition = ItemCondition.TOT;
            }
            BigDecimal penalty = penalties == null ? null : penalties.get(item.getId());
            if (penalty == null || penalty.compareTo(BigDecimal.ZERO) < 0) {
                penalty = switch (condition) {
                    case HU_HONG -> pricingService.calcDamagePenalty(item.getSach(), item.getSoLuong());
                    case MAT -> pricingService.calcLostPenalty(item.getSach(), item.getSoLuong());
                    default -> BigDecimal.ZERO;
                };
            }
            penalty = MoneyUtils.vnd(penalty);
            item.setTinhTrangTra(condition);
            item.setPhiHuHong(penalty);
            item.setGhiChuTra(note);
            item.setNgayTra(now);
            itemPenalty = itemPenalty.add(penalty);

            Book book = bookRepository.findByIdForUpdate(item.getSach().getId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy sách."));
            BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
            if (condition == ItemCondition.MAT) {
                book.setSoLuongTong(Math.max(0, book.getSoLuongTong() - item.getSoLuong()));
                book.setSoLuongCon(Math.min(book.getSoLuongCon(), book.getSoLuongTong()));
            } else {
                book.setSoLuongCon(Math.min(book.getSoLuongTong(), book.getSoLuongCon() + item.getSoLuong()));
            }
            Book saved = bookRepository.save(book);
            bookCreationHistoryService.recordUpdate(before, saved, staff, BookCreationMethod.ORDER);
        }

        long daysLate = 0;
        if (order.getNgayHenTra() != null) {
            daysLate = Math.max(0, ChronoUnit.DAYS.between(order.getNgayHenTra().toLocalDate(), LocalDate.now()));
        }
        BigDecimal lateFee = pricingService.calcLateFee(daysLate);
        BigDecimal totalPenalty = MoneyUtils.vnd(itemPenalty.add(lateFee));
        BigDecimal deductedFromDeposit = totalPenalty.min(order.getTongTienCoc());
        BigDecimal extraPenalty = MoneyUtils.vnd(totalPenalty.subtract(deductedFromDeposit));
        BigDecimal hoanCoc = MoneyUtils.vnd(order.getTongTienCoc().subtract(deductedFromDeposit));

        if (order.isCocTrongVi() && deductedFromDeposit.compareTo(BigDecimal.ZERO) > 0) {
            walletService.debitPenalty(order.getNguoiDung(), deductedFromDeposit,
                    itemPenalty.compareTo(BigDecimal.ZERO) > 0 ? WalletTxType.DAMAGE_PENALTY : WalletTxType.LATE_PENALTY,
                    order.getMaDon(), "Khấu trừ tiền cọc đơn " + order.getMaDon()
                            + (daysLate > 0 ? " (trễ " + daysLate + " ngày)" : ""));
        } else if (!order.isCocTrongVi() && hoanCoc.compareTo(BigDecimal.ZERO) > 0) {
            walletService.credit(order.getNguoiDung(), hoanCoc, WalletTxType.DEPOSIT_REFUND,
                    order.getMaDon(), "Hoàn tiền cọc đơn " + order.getMaDon());
        }

        order.setPhiPhat(totalPenalty);
        order.setPhiPhatConNo(extraPenalty);
        order.setDaThanhToanPhat(extraPenalty.compareTo(BigDecimal.ZERO) <= 0);
        order.setTienHoanCoc(hoanCoc);
        order.setTrangThai(OrderStatus.RETURNED);
        order.setNgayTraThucTe(now);
        order.setNgayHoanTat(now);
        order.setGhiChuNoiBo(appendNote(order.getGhiChuNoiBo(), note));
        order.setNhanVienXuLy(staff);
        addHistory(order, OrderStatus.RETURNED,
                "Đã nhận lại sách. Phạt: " + formatMoney(totalPenalty) + ", hoàn cọc: " + formatMoney(hoanCoc)
                        + (extraPenalty.compareTo(BigDecimal.ZERO) > 0
                        ? ", còn nợ phạt: " + formatMoney(extraPenalty) : ""),
                staff.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Hoàn tất trả sách - " + order.getMaDon(),
                "BookNest đã nhận lại sách. Tiền cọc hoàn về ví: " + formatMoney(hoanCoc)
                        + (totalPenalty.compareTo(BigDecimal.ZERO) > 0
                        ? ". Khoản khấu trừ: " + formatMoney(totalPenalty)
                        + (extraPenalty.compareTo(BigDecimal.ZERO) > 0
                        ? " (còn nợ " + formatMoney(extraPenalty) + " cần thanh toán bổ sung)." : ".")
                        : "."),
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder payRemainingPenalty(Long orderId, User actor, PaymentMethod method, String note) {
        RentalOrder order = lockOrder(orderId);
        if (order.isDaThanhToanPhat() || order.getPhiPhatConNo().compareTo(BigDecimal.ZERO) <= 0) {
            return order;
        }
        BigDecimal owed = MoneyUtils.vnd(order.getPhiPhatConNo());
        if (method == PaymentMethod.WALLET) {
            walletService.debitAvailable(order.getNguoiDung(), owed, WalletTxType.DAMAGE_PENALTY,
                    order.getMaDon(), "Thanh toán phí phạt còn thiếu đơn " + order.getMaDon());
        }
        order.setPhiPhatConNo(BigDecimal.ZERO);
        order.setDaThanhToanPhat(true);
        addHistory(order, order.getTrangThai(),
                "Đã thanh toán phí phạt bổ sung " + formatMoney(owed)
                        + (note == null || note.isBlank() ? "" : " (" + note + ")"),
                actor == null ? "Hệ thống" : actor.getHoTen());
        orderRepository.save(order);
        notificationService.tao(order.getNguoiDung(), "Đã thanh toán phí phạt đơn " + order.getMaDon(),
                "Khoản phí phạt bổ sung " + formatMoney(owed) + " đã được thanh toán hoàn tất.",
                NotificationType.PAYMENT, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public RentalOrder extendRental(Long orderId, User user, int extraDays) {
        RentalOrder order = lockOrder(orderId);
        if (!order.getNguoiDung().getId().equals(user.getId())) {
            throw new BusinessException("Bạn không có quyền gia hạn đơn này.");
        }
        if (order.getTrangThai() != OrderStatus.DELIVERED) {
            throw new BusinessException("Chỉ gia hạn được đơn đang trong thời gian thuê.");
        }
        int safeExtra = Math.max(1, extraDays);
        int maxDays = pricingService.getMaxRentalDays();
        if (order.getSoNgayThue() + safeExtra > maxDays) {
            throw new BusinessException("Tổng thời gian thuê sau gia hạn không được vượt quá " + maxDays + " ngày.");
        }
        BigDecimal extraFee = BigDecimal.ZERO;
        for (RentalOrderItem item : order.getChiTiet()) {
            BigDecimal oldFee = item.getPhiThue();
            BigDecimal newFee = pricingService.calcRentalFee(item.getSach(), order.getSoNgayThue() + safeExtra, item.getSoLuong());
            BigDecimal delta = newFee.subtract(oldFee).max(BigDecimal.ZERO);
            extraFee = extraFee.add(delta);
            item.setPhiThue(oldFee.add(delta));
        }
        extraFee = MoneyUtils.vnd(extraFee);
        if (extraFee.compareTo(BigDecimal.ZERO) > 0) {
            walletService.debitAvailable(user, extraFee, WalletTxType.RENTAL_FEE, order.getMaDon(),
                    "Gia hạn thuê thêm " + safeExtra + " ngày cho đơn " + order.getMaDon());
        }
        order.setSoNgayThue(order.getSoNgayThue() + safeExtra);
        order.setTongTienThue(MoneyUtils.vnd(order.getTongTienThue().add(extraFee)));
        order.setTongThanhToan(MoneyUtils.vnd(order.getTongThanhToan().add(extraFee)));
        LocalDateTime baseDue = order.getNgayHenTra() == null ? LocalDateTime.now() : order.getNgayHenTra();
        order.setNgayHenTra(baseDue.plusDays(safeExtra));
        addHistory(order, OrderStatus.DELIVERED,
                "Gia hạn thêm " + safeExtra + " ngày (phí bổ sung: " + formatMoney(extraFee) + "). Hạn trả mới: "
                        + order.getNgayHenTraDate(),
                user.getHoTen());
        orderRepository.save(order);
        notificationService.tao(user, "Gia hạn thành công đơn " + order.getMaDon(),
                "Hạn trả sách mới của bạn là " + order.getNgayHenTraDate() + ".",
                NotificationType.ORDER, "/don-thue/" + order.getId());
        return order;
    }

    @Transactional
    public void markCodCollected(Long orderId, User staff) {
        RentalOrder order = lockOrder(orderId);
        if (!order.isThanhToanVanChuyenKhiNhanHang()) {
            throw new BusinessException("Đơn này không thanh toán phí ship khi nhận hàng.");
        }
        order.setDaThuPhiVanChuyenCod(true);
        addHistory(order, order.getTrangThai(), "Đã thu phí vận chuyển COD: "
                + formatMoney(order.getPhiVanChuyen()), staff.getHoTen());
        orderRepository.save(order);
    }

    @Transactional
    public RentalOrder updateStatusFromSocket(Long orderId, OrderStatus target, User staff, String note) {
        return switch (target) {
            case CONFIRMED -> confirm(orderId, staff);
            case PACKING -> pack(orderId, staff);
            case SHIPPING -> ship(orderId, staff, note);
            case DELIVERED -> deliver(orderId, staff);
            case RETURNING -> startReturn(orderId, staff, note);
            default -> throw new BusinessException("Trạng thái " + target.getLabel()
                    + " không được cập nhật từ trạm kho.");
        };
    }

    public boolean canReview(User user, Book book) {
        if (user == null || book == null) {
            return false;
        }
        if (ebookAccessRepository.existsByNguoiDungIdAndSachId(user.getId(), book.getId())) {
            return true;
        }
        return itemRepository.countReceivedByUserAndBook(user.getId(), book.getId(),
                List.of(OrderStatus.DELIVERED, OrderStatus.RETURN_REQUESTED,
                        OrderStatus.RETURNING, OrderStatus.RETURNED)) > 0;
    }

    public long countByStatus(OrderStatus status) {
        return orderRepository.countByTrangThai(status);
    }

    public long countAll() {
        return orderRepository.count();
    }

    public long countForUser(User user) {
        return orderRepository.countByNguoiDungId(user.getId());
    }

    public List<RentalOrder> findOverdue() {
        return orderRepository.findOverdue(OrderStatus.DELIVERED, LocalDateTime.now());
    }

    public List<RentalOrder> findPendingOlderThan(int minutes) {
        return orderRepository.findPendingOlderThan(OrderStatus.PENDING_PAYMENT,
                LocalDateTime.now().minusMinutes(Math.max(1, minutes)));
    }

    public Map<OrderStatus, Long> statusSummary() {
        Map<OrderStatus, Long> result = new java.util.EnumMap<>(OrderStatus.class);
        for (Object[] row : orderRepository.countGroupByTrangThai()) {
            result.put((OrderStatus) row[0], (Long) row[1]);
        }
        return result;
    }

    @Transactional
    public int remindDueSoon(int days) {
        LocalDateTime now = LocalDateTime.now();
        List<RentalOrder> orders = orderRepository.findDueSoon(OrderStatus.DELIVERED,
                now, now.plusDays(Math.max(1, days)));
        int count = 0;
        for (RentalOrder order : orders) {
            if (order.getLanNhacTraCuoi() != null
                    && order.getLanNhacTraCuoi().isAfter(now.minusDays(1))) {
                continue;
            }
            notificationService.tao(order.getNguoiDung(), "Sắp đến hạn trả sách - " + order.getMaDon(),
                    "Đơn thuê của bạn sẽ đến hạn vào " + order.getNgayHenTraDate()
                            + ". Bạn có thể yêu cầu BookNest đến thu hồi sách tại nhà trong trang chi tiết đơn.",
                    NotificationType.ORDER, "/don-thue/" + order.getId());
            order.setLanNhacTraCuoi(now);
            orderRepository.save(order);
            count++;
        }
        return count;
    }

    @Transactional(readOnly = true)
    public List<String> socketOrders(OrderStatus status) {
        Page<RentalOrder> page = orderRepository.searchAdmin(null, status, null,
                org.springframework.data.domain.PageRequest.of(0, 100,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "ngayTao")));
        return page.stream()
                .map(order -> "ORDER|" + order.getId() + "|" + order.getMaDon() + "|"
                        + order.getTrangThai().name() + "|" + order.getNguoiDung().getHoTen() + "|"
                        + order.getTongSoLuongSach() + "|" + order.getTongThanhToan().toPlainString() + "|"
                        + order.getNgayTao())
                .toList();
    }

    public String nextOrderCode() {
        String code;
        int guard = 0;
        do {
            code = CodeGenerator.orderCode();
            guard++;
        } while (orderRepository.findByMaDon(code).isPresent() && guard < 20);
        return code;
    }

    private RentalOrder lockOrder(Long id) {
        return orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn thuê."));
    }

    /**
     * Khi đơn chờ thanh toán được thanh toán thành công, chỉ lúc này mới xóa
     * các sách thuộc đơn khỏi giỏ hàng (trừ đúng số lượng đã đặt).
     */
    private void removePaidItemsFromCart(RentalOrder order) {
        if (order.getNguoiDung() == null) {
            return;
        }
        Long userId = order.getNguoiDung().getId();
        for (RentalOrderItem item : order.getChiTiet()) {
            cartItemRepository.findByNguoiDungIdAndSachId(userId, item.getSach().getId())
                    .ifPresent(cartItem -> {
                        int remaining = cartItem.getSoLuong() - item.getSoLuong();
                        if (remaining <= 0) {
                            cartItemRepository.delete(cartItem);
                        } else {
                            cartItem.setSoLuong(remaining);
                            cartItemRepository.save(cartItem);
                        }
                    });
        }
    }

    private void addHistory(RentalOrder order, OrderStatus status, String note, String actor) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.setDonThue(order);
        history.setTrangThai(status);
        history.setGhiChu(note);
        history.setNguoiThucHien(actor);
        order.getLichSu().add(history);
    }

    private String appendNote(String oldNote, String newNote) {
        if (newNote == null || newNote.isBlank()) {
            return oldNote;
        }
        return oldNote == null || oldNote.isBlank() ? newNote : oldNote + " | " + newNote;
    }

    private String formatMoney(BigDecimal amount) {
        return String.format("%,.0f ₫", amount.doubleValue()).replace(',', '.');
    }
}
