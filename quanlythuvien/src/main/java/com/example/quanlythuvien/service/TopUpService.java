package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.TopUp;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.TopUpStatus;
import com.example.quanlythuvien.enums.WalletTxType;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.TopUpRepository;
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
public class TopUpService {

    private final TopUpRepository topUpRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final SettingService settingService;

    @Transactional
    public TopUp create(User user, BigDecimal amount) {
        BigDecimal min = MoneyUtils.vnd(settingService.getDecimal(SettingsKeys.MIN_TOPUP, "10000"));
        BigDecimal max = MoneyUtils.vnd(settingService.getDecimal(SettingsKeys.MAX_TOPUP, "100000000"));
        BigDecimal value = MoneyUtils.vnd(amount);
        if (value.compareTo(min) < 0) {
            throw new BusinessException("Số tiền nạp tối thiểu là " + String.format("%,.0f ₫", min.doubleValue()).replace(',', '.'));
        }
        if (value.compareTo(max) > 0) {
            throw new BusinessException("Số tiền nạp tối đa là " + String.format("%,.0f ₫", max.doubleValue()).replace(',', '.'));
        }
        TopUp topUp = new TopUp();
        topUp.setMaGiaoDich(nextCode());
        topUp.setNguoiDung(user);
        topUp.setSoTien(value);
        topUp.setTrangThai(TopUpStatus.PENDING);
        topUp.setNoiDung("NAP VI " + topUp.getMaGiaoDich());
        topUpRepository.save(topUp);
        notificationService.tao(user, "Tạo lệnh nạp tiền " + topUp.getMaGiaoDich(),
                "Quét mã VietQR để nạp " + String.format("%,.0f ₫", value.doubleValue()).replace(',', '.')
                        + " vào ví BookNest.",
                NotificationType.PAYMENT, "/vi/nap-tien/" + topUp.getId());
        return topUp;
    }

    public TopUp get(Long id) {
        return topUpRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy giao dịch nạp tiền."));
    }

    public TopUp getForUser(Long id, User user) {
        TopUp topUp = get(id);
        if (!topUp.getNguoiDung().getId().equals(user.getId())
                && user.getVaiTro() != com.example.quanlythuvien.enums.Role.ADMIN
                && user.getVaiTro() != com.example.quanlythuvien.enums.Role.STAFF) {
            throw new BusinessException("Bạn không có quyền xem giao dịch này.");
        }
        return topUp;
    }

    @Transactional
    public void customerReported(Long id, User user) {
        TopUp topUp = getForUser(id, user);
        if (topUp.getTrangThai() == TopUpStatus.CONFIRMED) {
            return;
        }
        if (topUp.getTrangThai() != TopUpStatus.PENDING && topUp.getTrangThai() != TopUpStatus.CUSTOMER_REPORTED) {
            throw new BusinessException("Giao dịch này không còn chờ thanh toán.");
        }
        topUp.setTrangThai(TopUpStatus.CUSTOMER_REPORTED);
        topUpRepository.save(topUp);
        notificationService.thongBaoAdmin("Khách báo đã nạp tiền " + topUp.getMaGiaoDich(),
                "Khách " + user.getHoTen() + " báo đã chuyển " + format(topUp.getSoTien())
                        + ". Vui lòng kiểm tra và xác nhận.",
                NotificationType.PAYMENT, "/admin/thanh-toan/nap-tien");
    }

    @Transactional
    public TopUp confirm(Long id, User admin) {
        TopUp topUp = topUpRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy giao dịch nạp tiền."));
        if (topUp.getTrangThai() == TopUpStatus.CONFIRMED) {
            return topUp;
        }
        if (topUp.getTrangThai() == TopUpStatus.CANCELLED) {
            throw new BusinessException("Giao dịch đã bị hủy.");
        }
        topUp.setTrangThai(TopUpStatus.CONFIRMED);
        topUp.setNgayXacNhan(LocalDateTime.now());
        topUp.setNguoiXacNhan(admin);
        topUpRepository.save(topUp);
        walletService.credit(topUp.getNguoiDung(), topUp.getSoTien(), WalletTxType.TOP_UP,
                topUp.getMaGiaoDich(), "Nạp tiền vào ví qua VietQR");
        notificationService.tao(topUp.getNguoiDung(), "Nạp tiền thành công",
                "Ví BookNest đã được cộng " + format(topUp.getSoTien()) + " từ giao dịch "
                        + topUp.getMaGiaoDich() + ".",
                NotificationType.PAYMENT, "/vi");
        return topUp;
    }

    @Transactional
    public TopUp cancel(Long id, User admin, String reason) {
        TopUp topUp = topUpRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy giao dịch nạp tiền."));
        if (topUp.getTrangThai() == TopUpStatus.CONFIRMED) {
            throw new BusinessException("Không thể hủy giao dịch đã xác nhận.");
        }
        topUp.setTrangThai(TopUpStatus.CANCELLED);
        topUpRepository.save(topUp);
        notificationService.tao(topUp.getNguoiDung(), "Lệnh nạp tiền đã hủy",
                "Giao dịch " + topUp.getMaGiaoDich() + " đã bị hủy."
                        + (reason == null || reason.isBlank() ? "" : " Lý do: " + reason),
                NotificationType.PAYMENT, "/vi");
        return topUp;
    }

    public Page<TopUp> listForUser(User user, Pageable pageable) {
        return topUpRepository.findByNguoiDungIdOrderByNgayTaoDesc(user.getId(), pageable);
    }

    public Page<TopUp> listAdmin(TopUpStatus status, Pageable pageable) {
        return status == null ? topUpRepository.findAllByOrderByNgayTaoDesc(pageable)
                : topUpRepository.findByTrangThaiOrderByNgayTaoDesc(status, pageable);
    }

    public long countPending() {
        return topUpRepository.countByTrangThai(TopUpStatus.PENDING)
                + topUpRepository.countByTrangThai(TopUpStatus.CUSTOMER_REPORTED);
    }

    public BigDecimal sumConfirmed() {
        return MoneyUtils.vnd(topUpRepository.sumByTrangThai(TopUpStatus.CONFIRMED));
    }

    public List<TopUp> findPendingOlderThan(int minutes) {
        return topUpRepository.findPendingOlderThan(List.of(TopUpStatus.PENDING), LocalDateTime.now().minusMinutes(minutes));
    }

    private String nextCode() {
        String code;
        int guard = 0;
        do {
            code = CodeGenerator.topUpCode();
            guard++;
        } while (topUpRepository.findByMaGiaoDich(code).isPresent() && guard < 20);
        return code;
    }

    private String format(BigDecimal amount) {
        return String.format("%,.0f ₫", amount.doubleValue()).replace(',', '.');
    }
}
