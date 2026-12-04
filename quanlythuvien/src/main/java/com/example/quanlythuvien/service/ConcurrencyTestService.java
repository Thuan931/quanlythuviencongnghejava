package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.ConcurrencyTestResult;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.Category;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.Wallet;
import com.example.quanlythuvien.enums.BookStatus;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.enums.WalletTxType;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.CategoryRepository;
import com.example.quanlythuvien.repository.UserRepository;
import com.example.quanlythuvien.repository.WalletRepository;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConcurrencyTestService {

    private static final String TEST_EMAIL = "test-concurrency@booknest.vn";
    private static final String TEST_BOOK_CODE = "TEST-CONCURRENCY";
    private static final int THREADS = 20;

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final WalletService walletService;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    public ConcurrencyTestResult testWalletDebit() {
        User user = ensureTestUser();
        resetWallet(user, BigDecimal.valueOf(1_000_000));
        BigDecimal amount = BigDecimal.valueOf(100_000);

        List<String> logs = Collections.synchronizedList(new ArrayList<>());
        List<String> threadNames = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();
        long start = System.currentTimeMillis();

        runConcurrently(index -> {
            String thread = Thread.currentThread().getName();
            threadNames.add(thread);
            try {
                walletService.debitAvailable(user, amount, WalletTxType.WITHDRAW,
                        "TEST-" + index, "Kiểm thử đồng thời: trừ ví 100.000 ₫");
                success.incrementAndGet();
                logs.add(thread + " → thành công (đã trừ 100.000 ₫)");
            } catch (Exception ex) {
                failure.incrementAndGet();
                logs.add(thread + " → thất bại: " + rootMessage(ex));
            }
        });

        long elapsed = System.currentTimeMillis() - start;
        BigDecimal finalBalance = walletRepository.findByNguoiDungId(user.getId())
                .map(Wallet::getSoDu).orElse(BigDecimal.ZERO);
        boolean dat = success.get() == 10 && failure.get() == 10
                && finalBalance.compareTo(BigDecimal.ZERO) == 0;
        return new ConcurrencyTestResult(
                "20 luồng cùng trừ 100.000 ₫ từ ví 1.000.000 ₫",
                THREADS,
                success.get(),
                failure.get(),
                elapsed,
                "1.000.000 ₫",
                format(finalBalance),
                "Đúng 10 giao dịch thành công, 10 giao dịch bị từ chối, số dư cuối 0 ₫",
                dat,
                logs,
                threadNames
        );
    }

    public ConcurrencyTestResult testStockDecrement() {
        Book book = ensureTestBook();
        resetStock(book, 5);

        List<String> logs = Collections.synchronizedList(new ArrayList<>());
        List<String> threadNames = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();
        long start = System.currentTimeMillis();

        runConcurrently(index -> {
            String thread = Thread.currentThread().getName();
            threadNames.add(thread);
            try {
                Boolean ok = transactionTemplate.execute(status -> {
                    Book locked = bookRepository.findByIdForUpdate(book.getId())
                            .orElseThrow(() -> new BusinessException("Không tìm thấy sách test."));
                    if (locked.getSoLuongCon() <= 0) {
                        throw new BusinessException("Hết sách trong kho");
                    }
                    locked.setSoLuongCon(locked.getSoLuongCon() - 1);
                    bookRepository.save(locked);
                    return true;
                });
                if (Boolean.TRUE.equals(ok)) {
                    success.incrementAndGet();
                    logs.add(thread + " → mượn thành công 1 bản");
                }
            } catch (Exception ex) {
                failure.incrementAndGet();
                logs.add(thread + " → thất bại: " + rootMessage(ex));
            }
        });

        long elapsed = System.currentTimeMillis() - start;
        int finalStock = bookRepository.findById(book.getId()).map(Book::getSoLuongCon).orElse(-1);
        boolean dat = success.get() == 5 && failure.get() == 15 && finalStock == 0;
        return new ConcurrencyTestResult(
                "20 luồng cùng mượn 1 bản từ kho còn 5 bản (khóa bi quan)",
                THREADS,
                success.get(),
                failure.get(),
                elapsed,
                "5 bản",
                finalStock + " bản",
                "Đúng 5 luồng mượn được, 15 luồng nhận lỗi hết sách, tồn kho cuối = 0",
                dat,
                logs,
                threadNames
        );
    }

    private void runConcurrently(java.util.function.IntConsumer task) {
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < THREADS; i++) {
            final int index = i + 1;
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    task.accept(index);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        try {
            ready.await(5, TimeUnit.SECONDS);
            start.countDown();
            executor.shutdown();
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }

    private User ensureTestUser() {
        return userRepository.findByEmail(TEST_EMAIL).orElseGet(() -> {
            User user = new User();
            user.setHoTen("Tài khoản kiểm thử đồng thời");
            user.setEmail(TEST_EMAIL);
            user.setMatKhau(passwordEncoder.encode("Test@123"));
            user.setVaiTro(Role.CUSTOMER);
            user.setDaXacThucEmail(true);
            user.setAnhDaiDien("/images/avatar-test.png");
            userRepository.save(user);
            Wallet wallet = new Wallet();
            wallet.setNguoiDung(user);
            wallet.setSoDu(BigDecimal.ZERO);
            walletRepository.save(wallet);
            return user;
        });
    }

    private void resetWallet(User user, BigDecimal balance) {
        transactionTemplate.executeWithoutResult(status -> {
            Wallet wallet = walletRepository.findByNguoiDungIdForUpdate(user.getId())
                    .orElseGet(() -> {
                        Wallet created = new Wallet();
                        created.setNguoiDung(user);
                        return walletRepository.save(created);
                    });
            wallet.setSoDu(balance);
            wallet.setTongRut(BigDecimal.ZERO);
            walletRepository.save(wallet);
        });
    }

    private Book ensureTestBook() {
        return bookRepository.findByMaSach(TEST_BOOK_CODE).orElseGet(() -> {
            Category category = categoryRepository.findAll().stream().findFirst()
                    .orElseThrow(() -> new BusinessException("Chưa có thể loại để tạo sách kiểm thử."));
            Book book = new Book();
            book.setMaSach(TEST_BOOK_CODE);
            book.setTenSach("Sách dùng cho kiểm thử đồng thời");
            book.setTacGia("BookNest");
            book.setTheLoai(category);
            book.setSoLuongTong(5);
            book.setSoLuongCon(5);
            book.setGiaBia(BigDecimal.valueOf(100_000));
            book.setTrangThai(BookStatus.HIDDEN);
            book.setChoThue(false);
            return bookRepository.save(book);
        });
    }

    private void resetStock(Book book, int stock) {
        transactionTemplate.executeWithoutResult(status -> {
            Book locked = bookRepository.findByIdForUpdate(book.getId()).orElse(book);
            locked.setSoLuongTong(Math.max(stock, locked.getSoLuongTong()));
            locked.setSoLuongCon(stock);
            bookRepository.save(locked);
        });
    }

    private String rootMessage(Throwable ex) {
        Throwable current = ex;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank() ? current.getClass().getSimpleName() : message;
    }

    private String format(BigDecimal amount) {
        return String.format("%,.0f ₫", MoneyUtils.vnd(amount).doubleValue()).replace(',', '.');
    }
}
