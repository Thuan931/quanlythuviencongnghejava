package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.Wallet;
import com.example.quanlythuvien.entity.WalletTransaction;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.WalletTxType;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.RentalOrderRepository;
import com.example.quanlythuvien.repository.WalletRepository;
import com.example.quanlythuvien.repository.WalletTransactionRepository;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WalletService {

    public static final List<OrderStatus> HOLD_STATUSES = List.of(
            OrderStatus.PAID,
            OrderStatus.CONFIRMED,
            OrderStatus.PACKING,
            OrderStatus.SHIPPING,
            OrderStatus.DELIVERED,
            OrderStatus.RETURN_REQUESTED,
            OrderStatus.RETURNING
    );

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final RentalOrderRepository rentalOrderRepository;

    @Transactional
    public Wallet getOrCreate(User user) {
        return walletRepository.findByNguoiDungId(user.getId()).orElseGet(() -> {
            Wallet wallet = new Wallet();
            wallet.setNguoiDung(user);
            wallet.setSoDu(BigDecimal.ZERO);
            return walletRepository.save(wallet);
        });
    }

    public Wallet getByUser(User user) {
        return walletRepository.findByNguoiDungId(user.getId())
                .orElseGet(() -> getOrCreate(user));
    }

    public BigDecimal getHeldDeposit(Long userId) {
        return MoneyUtils.vnd(rentalOrderRepository.sumHeldDeposit(userId, HOLD_STATUSES));
    }

    public BigDecimal getAvailable(User user) {
        Wallet wallet = getByUser(user);
        return MoneyUtils.max(BigDecimal.ZERO, wallet.getSoDu().subtract(getHeldDeposit(user.getId())));
    }

    public BigDecimal getAvailable(Wallet wallet) {
        return MoneyUtils.max(BigDecimal.ZERO, wallet.getSoDu().subtract(getHeldDeposit(wallet.getNguoiDung().getId())));
    }

    @Transactional
    public void thanhToanDonThue(User user, BigDecimal phiThue, BigDecimal phiShip, BigDecimal tienCoc,
                                 String maDon) {
        Wallet wallet = lockWallet(user);
        BigDecimal held = getHeldDeposit(user.getId());
        BigDecimal canDung = wallet.getSoDu().subtract(held);
        BigDecimal canThanhToan = phiThue.add(phiShip);
        BigDecimal canCo = canThanhToan.add(tienCoc);
        if (canDung.compareTo(canCo) < 0) {
            throw new BusinessException("Số dư khả dụng không đủ. Cần tối thiểu " + format(canCo)
                    + " (gồm phí thuê, phí ship và tiền cọc " + format(tienCoc)
                    + "), hiện có " + format(canDung) + ". Vui lòng nạp thêm tiền vào ví.");
        }
        wallet.setSoDu(wallet.getSoDu().subtract(canThanhToan));
        walletRepository.save(wallet);
        if (phiThue.compareTo(BigDecimal.ZERO) > 0) {
            ghiGiaoDich(wallet, WalletTxType.RENTAL_FEE, phiThue.negate(), maDon, "Phí thuê sách đơn " + maDon);
        }
        if (phiShip.compareTo(BigDecimal.ZERO) > 0) {
            ghiGiaoDich(wallet, WalletTxType.SHIPPING_FEE, phiShip.negate(), maDon, "Phí vận chuyển đơn " + maDon);
        }
    }

    @Transactional
    public void thanhToanEbook(User user, BigDecimal gia, String maDon) {
        Wallet wallet = lockWallet(user);
        BigDecimal held = getHeldDeposit(user.getId());
        BigDecimal canDung = wallet.getSoDu().subtract(held);
        if (canDung.compareTo(gia) < 0) {
            throw new BusinessException("Số dư khả dụng không đủ để mua sách điện tử. Cần " + format(gia)
                    + ", hiện có " + format(canDung) + ".");
        }
        wallet.setSoDu(wallet.getSoDu().subtract(gia));
        walletRepository.save(wallet);
        ghiGiaoDich(wallet, WalletTxType.EBOOK_PURCHASE, gia.negate(), maDon, "Mua sách điện tử " + maDon);
    }

    @Transactional
    public WalletTransaction debitAvailable(User user, BigDecimal amount, WalletTxType type, String ref, String desc) {
        Wallet wallet = lockWallet(user);
        BigDecimal canDung = wallet.getSoDu().subtract(getHeldDeposit(user.getId()));
        if (canDung.compareTo(amount) < 0) {
            throw new BusinessException("Số dư khả dụng không đủ. Cần " + format(amount)
                    + ", hiện có " + format(canDung) + ".");
        }
        wallet.setSoDu(wallet.getSoDu().subtract(amount));
        if (type == WalletTxType.WITHDRAW) {
            wallet.setTongRut(wallet.getTongRut().add(amount));
        }
        walletRepository.save(wallet);
        return ghiGiaoDich(wallet, type, amount.negate(), ref, desc);
    }

    @Transactional
    public WalletTransaction debitPenalty(User user, BigDecimal amount, WalletTxType type, String ref, String desc) {
        Wallet wallet = lockWallet(user);
        if (wallet.getSoDu().compareTo(amount) < 0) {
            throw new BusinessException("Số dư ví không đủ để trừ khoản phạt " + format(amount)
                    + ". Vui lòng nạp thêm tiền.");
        }
        wallet.setSoDu(wallet.getSoDu().subtract(amount));
        walletRepository.save(wallet);
        return ghiGiaoDich(wallet, type, amount.negate(), ref, desc);
    }

    @Transactional
    public WalletTransaction credit(User user, BigDecimal amount, WalletTxType type, String ref, String desc) {
        Wallet wallet = lockWallet(user);
        wallet.setSoDu(wallet.getSoDu().add(amount));
        if (type == WalletTxType.TOP_UP) {
            wallet.setTongNap(wallet.getTongNap().add(amount));
        }
        walletRepository.save(wallet);
        return ghiGiaoDich(wallet, type, amount, ref, desc);
    }

    @Transactional
    public WalletTransaction adjust(User user, BigDecimal amount, String reason, User admin) {
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            throw new BusinessException("Số tiền điều chỉnh phải khác 0.");
        }
        Wallet wallet = lockWallet(user);
        if (amount.compareTo(BigDecimal.ZERO) < 0 && wallet.getSoDu().compareTo(amount.abs()) < 0) {
            throw new BusinessException("Số dư ví không đủ để trừ.");
        }
        wallet.setSoDu(wallet.getSoDu().add(amount));
        walletRepository.save(wallet);
        String desc = "Điều chỉnh bởi " + (admin == null ? "hệ thống" : admin.getHoTen()) + ": " + reason;
        return ghiGiaoDich(wallet, WalletTxType.ADJUSTMENT, amount, null, desc);
    }

    public Page<WalletTransaction> history(User user, Pageable pageable) {
        return transactionRepository.findByViNguoiDungIdOrderByNgayTaoDesc(user.getId(), pageable);
    }

    public List<WalletTransaction> recent(User user) {
        return transactionRepository.findTop10ByViNguoiDungIdOrderByNgayTaoDesc(user.getId());
    }

    public BigDecimal tongSoDu() {
        return MoneyUtils.vnd(walletRepository.sumSoDu());
    }

    private Wallet lockWallet(User user) {
        return walletRepository.findByNguoiDungIdForUpdate(user.getId())
                .orElseThrow(() -> new BusinessException("Không tìm thấy ví của người dùng."));
    }

    private WalletTransaction ghiGiaoDich(Wallet wallet, WalletTxType type, BigDecimal amount,
                                          String ref, String desc) {
        WalletTransaction tx = new WalletTransaction();
        tx.setVi(wallet);
        tx.setLoai(type);
        tx.setSoTien(MoneyUtils.vnd(amount));
        tx.setSoDuSau(MoneyUtils.vnd(wallet.getSoDu()));
        tx.setMaThamChieu(ref);
        tx.setMoTa(desc);
        return transactionRepository.save(tx);
    }

    private String format(BigDecimal amount) {
        return String.format("%,.0f ₫", amount.doubleValue()).replace(',', '.');
    }
}
