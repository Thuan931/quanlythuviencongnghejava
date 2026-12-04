package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.NotificationForm;
import com.example.quanlythuvien.entity.Notification;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.NotificationRepository;
import com.example.quanlythuvien.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final AsyncNotificationPusher pusher;

    @Transactional
    public Notification tao(User user, String tieuDe, String noiDung, NotificationType loai, String link) {
        Notification notification = new Notification();
        notification.setNguoiDung(user);
        notification.setTieuDe(tieuDe);
        notification.setNoiDung(noiDung);
        notification.setLoai(loai == null ? NotificationType.SYSTEM : loai);
        notification.setLink(link);
        notificationRepository.save(notification);
        if (user != null && user.getEmail() != null) {
            pusher.push(user.getEmail(), tieuDe, noiDung, link,
                    (loai == null ? NotificationType.SYSTEM : loai).name());
        }
        return notification;
    }

    @Transactional
    public void thongBaoAdmin(String tieuDe, String noiDung, NotificationType loai, String link) {
        List<User> staff = userRepository.findByVaiTroIn(List.of(Role.ADMIN, Role.STAFF));
        for (User user : staff) {
            tao(user, tieuDe, noiDung, loai, link);
        }
    }

    @Transactional
    public int guiThongBao(NotificationForm form) {
        List<User> nguoiNhan = new ArrayList<>();
        switch (form.getDoiTuong() == null ? "ALL" : form.getDoiTuong()) {
            case "CUSTOMER" -> nguoiNhan.addAll(userRepository.findByVaiTro(Role.CUSTOMER));
            case "STAFF" -> nguoiNhan.addAll(userRepository.findByVaiTroIn(List.of(Role.ADMIN, Role.STAFF)));
            case "ONE", "EMAIL" -> {
                User user = userRepository.findByEmail(form.getEmail() == null ? "" : form.getEmail().trim().toLowerCase())
                        .orElseThrow(() -> new BusinessException("Không tìm thấy người dùng có email này."));
                nguoiNhan.add(user);
            }
            default -> nguoiNhan.addAll(userRepository.findAll());
        }
        for (User user : nguoiNhan) {
            tao(user, form.getTieuDe(), form.getNoiDung(), form.getLoai(), null);
        }
        return nguoiNhan.size();
    }

    public Notification getForUser(Long id, User user) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông báo."));
        if (!notification.getNguoiDung().getId().equals(user.getId())) {
            throw new BusinessException("Bạn không có quyền xem thông báo này.");
        }
        return notification;
    }

    public Page<Notification> listForUser(Long userId, Pageable pageable) {
        return notificationRepository.findByNguoiDungIdOrderByNgayTaoDesc(userId, pageable);
    }

    public List<Notification> recent(Long userId) {
        return notificationRepository.findTop10ByNguoiDungIdOrderByNgayTaoDesc(userId);
    }

    public long countUnread(Long userId) {
        return notificationRepository.countByNguoiDungIdAndDaDocFalse(userId);
    }

    @Transactional
    public void danhDauDaDoc(Long id, User user) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông báo."));
        if (!notification.getNguoiDung().getId().equals(user.getId())) {
            throw new BusinessException("Bạn không có quyền thay đổi thông báo này.");
        }
        notification.setDaDoc(true);
        notification.setNgayDoc(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Transactional
    public void danhDauTatCa(Long userId) {
        notificationRepository.markAllRead(userId, LocalDateTime.now());
    }
}
