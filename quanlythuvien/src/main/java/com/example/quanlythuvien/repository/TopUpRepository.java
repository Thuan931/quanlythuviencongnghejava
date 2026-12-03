package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.TopUp;
import com.example.quanlythuvien.enums.TopUpStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TopUpRepository extends JpaRepository<TopUp, Long> {

    Optional<TopUp> findByMaGiaoDich(String maGiaoDich);

    Page<TopUp> findByNguoiDungIdOrderByNgayTaoDesc(Long userId, Pageable pageable);

    Page<TopUp> findByTrangThaiOrderByNgayTaoDesc(TopUpStatus trangThai, Pageable pageable);

    Page<TopUp> findAllByOrderByNgayTaoDesc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TopUp t where t.id = :id")
    Optional<TopUp> findByIdForUpdate(@Param("id") Long id);

    long countByTrangThai(TopUpStatus trangThai);

    @Query("select coalesce(sum(t.soTien), 0) from TopUp t where t.trangThai = :trangThai")
    BigDecimal sumByTrangThai(@Param("trangThai") TopUpStatus trangThai);

    @Query("select t from TopUp t where t.trangThai in :trangThais and t.ngayTao < :truoc")
    List<TopUp> findPendingOlderThan(@Param("trangThais") List<TopUpStatus> trangThais,
                                     @Param("truoc") LocalDateTime truoc);
}
