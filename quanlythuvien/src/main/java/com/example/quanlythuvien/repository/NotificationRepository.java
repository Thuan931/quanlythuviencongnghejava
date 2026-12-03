package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByNguoiDungIdOrderByNgayTaoDesc(Long userId, Pageable pageable);

    Page<Notification> findAllByOrderByNgayTaoDesc(Pageable pageable);

    List<Notification> findTop10ByNguoiDungIdOrderByNgayTaoDesc(Long userId);

    long countByNguoiDungIdAndDaDocFalse(Long userId);

    @Query("select n from Notification n where n.nguoiDung.id = :userId and n.daDoc = false order by n.ngayTao desc")
    List<Notification> findUnread(@Param("userId") Long userId);

    @Modifying
    @Query("update Notification n set n.daDoc = true, n.ngayDoc = :now where n.nguoiDung.id = :userId and n.daDoc = false")
    int markAllRead(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
