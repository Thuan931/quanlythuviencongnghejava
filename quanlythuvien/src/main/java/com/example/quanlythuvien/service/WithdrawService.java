package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.WithdrawForm;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.WithdrawRequest;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.WalletTxType;
import com.example.quanlythuvien.enums.WithdrawStatus;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.WithdrawRequestRepository;
import com.example.quanlythuvien.util.CodeGenerator;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class WithdrawService {

    private final WithdrawRequestRepository withdrawRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final SettingService settingService;

    @Transactional
    public WithdrawRequest create(User user, WithdrawForm form) {
        BigDecimal amount = MoneyUtils.vnd(form.getSoTien());
        BigDecimal min = MoneyUtils.vnd(settingService.getDecimal(SettingsKeys.MIN_WITHDRAW, "50000"));
        if (amount.compareTo(min) < 0) {
            throw new BusinessException("Số tiền rút tối thiểu là " + format(min) + ".");
        }
        WithdrawRequest request = new WithdrawRequest();
        request.setMaGiaoDich(nextCode());
        request.setNguoiDung(user);
        request.setSoTien(amount);
        request.setTenNganHang(form.getTenNganHang().trim());
        request.setSoTaiKhoan(form.getSoTaiKhoan().trim());
        request.setChuTaiKhoan(form.getChuTaiKhoan().trim());
        request.setGhiChu(form.getGhiChu());
        request.setTrangThai(WithdrawStatus.PENDING);

        walletService.debitAvailable(user, amount, WalletTxType.WITHDRAW, request.getMaGiaoDich(),
                "Tạo yêu cầu rút tiền về " + request.getTenNganHang());
        withdrawRepository.save(request);
        notificationService.tao(user, "Đã tạo yêu cầu rút tiền " + request.getMaGiaoDich(),
                "Yêu cầu rút " + format(amount) + " đang chờ quản trị viên duyệt. Tiền đã được tạm giữ từ ví.",
                NotificationType.PAYMENT, "/vi");
        notificationService.thongBaoAdmin("Yêu cầu rút tiền mới",
                user.getHoTen() + " yêu cầu rút " + format(amount) + " về " + request.getTenNganHang()
                        + " - STK " + request.getSoTaiKhoan() + ".",
                NotificationType.PAYMENT, "/admin/thanh-toan/rut-tien");
        return request;
    }

    public WithdrawRequest get(Long id) {
        return withdrawRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu rút tiền."));
    }

    @Transactional
    public WithdrawRequest approve(Long id, User admin, String note) {
        WithdrawRequest request = withdrawRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu rút tiền."));
        if (request.getTrangThai() != WithdrawStatus.PENDING) {
            throw new BusinessException("Yêu cầu này đã được xử lý.");
        }
        request.setTrangThai(WithdrawStatus.APPROVED);
        request.setNgayDuyet(LocalDateTime.now());
        request.setNguoiDuyet(admin);
        request.setGhiChu(note);
        withdrawRepository.save(request);
        notificationService.tao(request.getNguoiDung(), "Rút tiền thành công",
                "Yêu cầu " + request.getMaGiaoDich() + " đã được duyệt. BookNest đã chuyển "
                        + format(request.getSoTien()) + " về tài khoản " + request.getSoTaiKhoan() + ".",
                NotificationType.PAYMENT, "/vi");
        return request;
    }

    @Transactional
    public WithdrawRequest reject(Long id, User admin, String reason) {
        WithdrawRequest request = withdrawRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu rút tiền."));
        if (request.getTrangThai() != WithdrawStatus.PENDING) {
            throw new BusinessException("Yêu cầu này đã được xử lý.");
        }
        request.setTrangThai(WithdrawStatus.REJECTED);
        request.setNgayDuyet(LocalDateTime.now());
        request.setNguoiDuyet(admin);
        request.setGhiChu(reason);
        withdrawRepository.save(request);
        walletService.credit(request.getNguoiDung(), request.getSoTien(), WalletTxType.REFUND,
                request.getMaGiaoDich(), "Hoàn tiền do yêu cầu rút bị từ chối");
        notificationService.tao(request.getNguoiDung(), "Yêu cầu rút tiền bị từ chối",
                "Yêu cầu " + request.getMaGiaoDich() + " bị từ chối. Số tiền " + format(request.getSoTien())
                        + " đã được hoàn lại vào ví."
                        + (reason == null || reason.isBlank() ? "" : " Lý do: " + reason),
                NotificationType.PAYMENT, "/vi");
        return request;
    }

    public Page<WithdrawRequest> listForUser(User user, Pageable pageable) {
        return withdrawRepository.findByNguoiDungIdOrderByNgayTaoDesc(user.getId(), pageable);
    }

    public Page<WithdrawRequest> listAdmin(WithdrawStatus status, Pageable pageable) {
        return status == null ? withdrawRepository.findAllByOrderByNgayTaoDesc(pageable)
                : withdrawRepository.findByTrangThaiOrderByNgayTaoDesc(status, pageable);
    }

    public long countPending() {
        return withdrawRepository.countByTrangThai(WithdrawStatus.PENDING);
    }

    public BigDecimal sumApproved() {
        return MoneyUtils.vnd(withdrawRepository.sumByTrangThai(WithdrawStatus.APPROVED));
    }

    private String nextCode() {
        String code;
        int guard = 0;
        do {
            code = CodeGenerator.withdrawCode();
            guard++;
        } while (withdrawRepository.findByMaGiaoDich(code).isPresent() && guard < 20);
        return code;
    }

    private String format(BigDecimal amount) {
        return String.format("%,.0f ₫", amount.doubleValue()).replace(',', '.');
    }
}
