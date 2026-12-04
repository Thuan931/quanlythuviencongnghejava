package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.ChangePasswordForm;
import com.example.quanlythuvien.dto.ProfileForm;
import com.example.quanlythuvien.dto.RegisterForm;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.Wallet;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.UserRepository;
import com.example.quanlythuvien.repository.WalletRepository;
import com.example.quanlythuvien.util.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @Transactional
    public User register(RegisterForm form) {
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Email này đã được sử dụng. Vui lòng đăng nhập hoặc dùng email khác.");
        }
        if (!form.getMatKhau().equals(form.getXacNhanMatKhau())) {
            throw new BusinessException("Mật khẩu xác nhận không khớp.");
        }
        if (!form.isDongYDieuKhoan()) {
            throw new BusinessException("Vui lòng đồng ý với điều khoản sử dụng.");
        }

        User user = new User();
        user.setHoTen(form.getHoTen().trim());
        user.setEmail(email);
        user.setMatKhau(passwordEncoder.encode(form.getMatKhau()));
        user.setSoDienThoai(form.getSoDienThoai());
        user.setVaiTro(Role.CUSTOMER);
        user.setDaXacThucEmail(true);
        user.setAnhDaiDien("https://api.dicebear.com/9.x/initials/svg?seed=" + TextUtils.initials(form.getHoTen()));
        userRepository.save(user);

        Wallet wallet = new Wallet();
        wallet.setNguoiDung(user);
        wallet.setSoDu(java.math.BigDecimal.ZERO);
        walletRepository.save(wallet);
        user.setVi(wallet);

        notificationService.tao(user, "Chào mừng đến BookNest",
                "Tài khoản của bạn đã được tạo thành công. Nạp tiền vào ví để bắt đầu mượn sách và mua sách điện tử.",
                NotificationType.SYSTEM, "/vi");
        return user;
    }

    @Transactional
    public User createOrLinkGoogle(String emailInput, String hoTen) {
        return createOrLinkGoogle(emailInput, hoTen, null);
    }

    @Transactional
    public User createOrLinkGoogle(String emailInput, String hoTen, String avatarUrl) {
        String email = emailInput.trim().toLowerCase(Locale.ROOT);
        Optional<User> existing = userRepository.findByEmail(email);
        User user;
        if (existing.isPresent()) {
            user = existing.get();
            user.setDaXacThucGoogle(true);
            user.setDaXacThucEmail(true);
            if (avatarUrl != null && !avatarUrl.isBlank()) {
                user.setAnhDaiDien(avatarUrl);
            } else if (user.getAnhDaiDien() == null || user.getAnhDaiDien().isBlank()) {
                user.setAnhDaiDien("https://api.dicebear.com/9.x/initials/svg?seed=" + TextUtils.initials(user.getHoTen()));
            }
            userRepository.save(user);
            return user;
        }

        user = new User();
        user.setHoTen(hoTen == null || hoTen.isBlank() ? email.substring(0, email.indexOf('@')) : hoTen.trim());
        user.setEmail(email);
        user.setMatKhau(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setVaiTro(Role.CUSTOMER);
        user.setDaXacThucGoogle(true);
        user.setDaXacThucEmail(true);
        user.setAnhDaiDien(avatarUrl != null && !avatarUrl.isBlank()
                ? avatarUrl
                : "https://api.dicebear.com/9.x/initials/svg?seed=" + TextUtils.initials(user.getHoTen()));
        userRepository.save(user);

        Wallet wallet = new Wallet();
        wallet.setNguoiDung(user);
        wallet.setSoDu(java.math.BigDecimal.ZERO);
        walletRepository.save(wallet);
        user.setVi(wallet);

        notificationService.tao(user, "Chào mừng đến BookNest",
                "Bạn đã đăng nhập bằng Google. Hãy nạp tiền vào ví để bắt đầu mượn sách.",
                NotificationType.SYSTEM, "/vi");
        return user;
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy người dùng."));
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
    }

    public User requireUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new BusinessException("Vui lòng đăng nhập để tiếp tục.");
        }
        return findByEmail(authentication.getName())
                .orElseThrow(() -> new BusinessException("Phiên đăng nhập không hợp lệ."));
    }

    public Optional<User> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return findByEmail(authentication.getName());
    }

    public Page<User> search(String keyword, Role role, Pageable pageable) {
        return userRepository.search(keyword == null || keyword.isBlank() ? null : keyword.trim(), role, pageable);
    }

    public List<User> findAdminsAndStaff() {
        return userRepository.findByVaiTroIn(List.of(Role.ADMIN, Role.STAFF));
    }

    public List<User> findCustomers() {
        return userRepository.findByVaiTro(Role.CUSTOMER);
    }

    public long countCustomers() {
        return userRepository.countByVaiTro(Role.CUSTOMER);
    }

    public long countAll() {
        return userRepository.count();
    }

    @Transactional
    public void updateProfile(User user, ProfileForm form) {
        user.setHoTen(form.getHoTen().trim());
        user.setSoDienThoai(form.getSoDienThoai());
        user.setDiaChi(form.getDiaChi());
        user.setTenNganHang(form.getTenNganHang());
        user.setSoTaiKhoan(form.getSoTaiKhoan());
        user.setChuTaiKhoan(form.getChuTaiKhoan());
        userRepository.save(user);
    }

    @Transactional
    public void changePassword(User user, ChangePasswordForm form) {
        if (!passwordEncoder.matches(form.getMatKhauCu(), user.getMatKhau())) {
            throw new BusinessException("Mật khẩu hiện tại không đúng.");
        }
        if (!form.getMatKhauMoi().equals(form.getXacNhanMatKhauMoi())) {
            throw new BusinessException("Mật khẩu mới xác nhận không khớp.");
        }
        user.setMatKhau(passwordEncoder.encode(form.getMatKhauMoi()));
        userRepository.save(user);
    }

    @Transactional
    public void markLogin(User user) {
        user.setNgayDangNhapCuoi(LocalDateTime.now());
        userRepository.save(user);
    }

    @Transactional
    public void updateRole(Long userId, Role role) {
        User user = findById(userId);
        user.setVaiTro(role);
        userRepository.save(user);
    }

    public boolean isAdmin(User user) {
        return user != null && user.getVaiTro() == Role.ADMIN;
    }

    public boolean isStaff(User user) {
        return user != null && (user.getVaiTro() == Role.STAFF || user.getVaiTro() == Role.ADMIN);
    }
}
