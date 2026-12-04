package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.CategoryRevenue;
import com.example.quanlythuvien.dto.DashboardStats;
import com.example.quanlythuvien.dto.ReportData;
import com.example.quanlythuvien.dto.RevenuePoint;
import com.example.quanlythuvien.dto.TopBookRow;
import com.example.quanlythuvien.dto.TopCustomerRow;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.enums.EbookOrderStatus;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.PaymentStatus;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.enums.TopUpStatus;
import com.example.quanlythuvien.enums.WithdrawStatus;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.EbookOrderRepository;
import com.example.quanlythuvien.repository.RentalOrderItemRepository;
import com.example.quanlythuvien.repository.RentalOrderRepository;
import com.example.quanlythuvien.repository.ReviewRepository;
import com.example.quanlythuvien.repository.TopUpRepository;
import com.example.quanlythuvien.repository.UserRepository;
import com.example.quanlythuvien.repository.WalletRepository;
import com.example.quanlythuvien.repository.WithdrawRequestRepository;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd/MM");

    private final RentalOrderRepository orderRepository;
    private final RentalOrderItemRepository itemRepository;
    private final EbookOrderRepository ebookOrderRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final TopUpRepository topUpRepository;
    private final WithdrawRequestRepository withdrawRequestRepository;

    public DashboardStats dashboard() {
        LocalDate today = LocalDate.now();
        LocalDateTime startToday = today.atStartOfDay();
        LocalDateTime endToday = today.atTime(LocalTime.MAX);
        LocalDateTime startMonth = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        BigDecimal todayRevenue = revenue(startToday, endToday);
        BigDecimal monthRevenue = revenue(startMonth, now);
        BigDecimal totalRevenue = MoneyUtils.vnd(
                orderRepository.sumAllRentalRevenue(PaymentStatus.PAID)
                        .add(ebookOrderRepository.sumRevenue(EbookOrderStatus.PAID,
                                LocalDateTime.of(2000, 1, 1, 0, 0), now)));

        long donChoXacNhan = orderRepository.countByTrangThai(OrderStatus.PAID)
                + orderRepository.countByTrangThai(OrderStatus.CONFIRMED);
        long donDangThue = orderRepository.countByTrangThai(OrderStatus.DELIVERED);
        long donQuaHan = orderRepository.findOverdue(OrderStatus.DELIVERED, now).size();

        return new DashboardStats(
                todayRevenue,
                monthRevenue,
                totalRevenue,
                donChoXacNhan,
                donDangThue,
                donQuaHan,
                bookRepository.count(),
                userRepository.countByVaiTro(Role.CUSTOMER),
                ebookOrderRepository.countByTrangThai(EbookOrderStatus.PAID),
                topUpRepository.countByTrangThai(TopUpStatus.PENDING)
                        + topUpRepository.countByTrangThai(TopUpStatus.CUSTOMER_REPORTED),
                withdrawRequestRepository.countByTrangThai(WithdrawStatus.PENDING),
                reviewRepository.countByHienThiFalse(),
                MoneyUtils.vnd(walletRepository.sumSoDu()),
                MoneyUtils.vnd(bookRepository.sumGiaTriKho())
        );
    }

    public BigDecimal revenue(LocalDate from, LocalDate to) {
        return revenue(from.atStartOfDay(), to.atTime(LocalTime.MAX));
    }

    public BigDecimal revenue(LocalDateTime from, LocalDateTime to) {
        BigDecimal rental = orderRepository.sumRentalRevenue(PaymentStatus.PAID, from, to);
        BigDecimal ebook = ebookOrderRepository.sumRevenue(EbookOrderStatus.PAID, from, to);
        BigDecimal penalty = orderRepository.sumPenaltyRevenue(from, to);
        return MoneyUtils.vnd(rental.add(ebook).add(penalty));
    }

    public List<RevenuePoint> revenueByDay(LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.atTime(LocalTime.MAX);
        Map<LocalDate, BigDecimal> byDay = new LinkedHashMap<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            byDay.put(date, BigDecimal.ZERO);
        }
        mergeRevenue(byDay, orderRepository.revenueByDay(PaymentStatus.PAID, start, end));
        mergeRevenue(byDay, ebookOrderRepository.revenueByDay(EbookOrderStatus.PAID, start, end));

        List<RevenuePoint> points = new ArrayList<>();
        for (Map.Entry<LocalDate, BigDecimal> entry : byDay.entrySet()) {
            points.add(new RevenuePoint(entry.getKey().format(DAY_LABEL), MoneyUtils.vnd(entry.getValue())));
        }
        return points;
    }

    public ReportData buildReport(LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.atTime(LocalTime.MAX);
        BigDecimal rental = MoneyUtils.vnd(orderRepository.sumRentalRevenue(PaymentStatus.PAID, start, end));
        BigDecimal ebook = MoneyUtils.vnd(ebookOrderRepository.sumRevenue(EbookOrderStatus.PAID, start, end));
        BigDecimal penalty = MoneyUtils.vnd(orderRepository.sumPenaltyRevenue(start, end));

        List<TopBookRow> topBooks = new ArrayList<>();
        for (Object[] row : itemRepository.topBooks(PaymentStatus.PAID, PageRequest.of(0, 10))) {
            topBooks.add(new TopBookRow((Book) row[0], ((Number) row[1]).longValue()));
        }

        List<CategoryRevenue> categories = new ArrayList<>();
        for (Object[] row : itemRepository.revenueByCategory(PaymentStatus.PAID, start, end)) {
            categories.add(new CategoryRevenue(
                    row[0] == null ? "Chưa phân loại" : String.valueOf(row[0]),
                    MoneyUtils.vnd((BigDecimal) row[1]),
                    ((Number) row[2]).longValue()));
        }

        List<TopCustomerRow> topCustomers = new ArrayList<>();
        for (Object[] row : orderRepository.topCustomers(PaymentStatus.PAID, start, end, PageRequest.of(0, 10))) {
            topCustomers.add(new TopCustomerRow(
                    String.valueOf(row[0]),
                    String.valueOf(row[1]),
                    ((Number) row[2]).longValue(),
                    MoneyUtils.vnd((BigDecimal) row[3])));
        }

        Map<String, Long> statuses = new LinkedHashMap<>();
        for (Object[] row : orderRepository.countGroupByTrangThai()) {
            OrderStatus status = (OrderStatus) row[0];
            statuses.put(status.getLabel(), ((Number) row[1]).longValue());
        }

        long newCustomers = userRepository.countNewUsers(Role.CUSTOMER, start);

        return new ReportData(
                from,
                to,
                rental,
                ebook,
                penalty,
                MoneyUtils.vnd(rental.add(ebook).add(penalty)),
                orderRepository.countPaidBetween(PaymentStatus.PAID, start, end),
                ebookOrderRepository.countPaidBetween(EbookOrderStatus.PAID, start, end),
                newCustomers,
                revenueByDay(from, to),
                topBooks,
                categories,
                statuses,
                topCustomers
        );
    }

    public List<RevenuePoint> lastDays(int days) {
        LocalDate to = LocalDate.now();
        return revenueByDay(to.minusDays(Math.max(1, days) - 1L), to);
    }

    private void mergeRevenue(Map<LocalDate, BigDecimal> target, List<Object[]> rows) {
        for (Object[] row : rows) {
            LocalDate date = toLocalDate(row[0]);
            BigDecimal amount = row[1] == null ? BigDecimal.ZERO : (BigDecimal) row[1];
            if (date != null && target.containsKey(date)) {
                target.put(date, target.get(date).add(amount));
            }
        }
    }

    private LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime().toLocalDate();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toLocalDate();
        }
        if (value instanceof java.util.Date date) {
            return new java.sql.Date(date.getTime()).toLocalDate();
        }
        return LocalDate.parse(String.valueOf(value).substring(0, 10));
    }
}
