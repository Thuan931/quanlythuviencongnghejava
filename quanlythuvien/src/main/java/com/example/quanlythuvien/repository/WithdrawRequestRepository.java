package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.WithdrawRequest;
import com.example.quanlythuvien.enums.WithdrawStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface WithdrawRequestRepository extends JpaRepository<WithdrawRequest, Long> {

    Page<WithdrawRequest> findAllByOrderByNgayTaoDesc(Pageable pageable);

    Page<WithdrawRequest> findByTrangThaiOrderByNgayTaoDesc(WithdrawStatus trangThai, Pageable pageable);

    Page<WithdrawRequest> findByNguoiDungIdOrderByNgayTaoDesc(Long userId, Pageable pageable);

    Optional<WithdrawRequest> findByMaGiaoDich(String maGiaoDich);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WithdrawRequest w where w.id = :id")
    Optional<WithdrawRequest> findByIdForUpdate(@Param("id") Long id);

    long countByTrangThai(WithdrawStatus trangThai);

    @Query("select coalesce(sum(w.soTien), 0) from WithdrawRequest w where w.trangThai = :trangThai")
    BigDecimal sumByTrangThai(@Param("trangThai") WithdrawStatus trangThai);
}
