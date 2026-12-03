package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.EbookOrder;
import com.example.quanlythuvien.enums.EbookOrderStatus;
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

public interface EbookOrderRepository extends JpaRepository<EbookOrder, Long> {

    Optional<EbookOrder> findByMaDon(String maDon);

    Page<EbookOrder> findByNguoiDungIdOrderByNgayTaoDesc(Long userId, Pageable pageable);

    Page<EbookOrder> findByTrangThaiOrderByNgayTaoDesc(EbookOrderStatus trangThai, Pageable pageable);

    Page<EbookOrder> findAllByOrderByNgayTaoDesc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from EbookOrder e where e.id = :id")
    Optional<EbookOrder> findByIdForUpdate(@Param("id") Long id);

    long countByTrangThai(EbookOrderStatus trangThai);

    long countBySachId(Long sachId);

    @Query("""
            select coalesce(sum(e.gia), 0) from EbookOrder e
            where e.trangThai = :trangThai and e.ngayThanhToan between :from and :to
            """)
    BigDecimal sumRevenue(@Param("trangThai") EbookOrderStatus trangThai,
                          @Param("from") LocalDateTime from,
                          @Param("to") LocalDateTime to);

    @Query("select e from EbookOrder e where e.trangThai = :trangThai and e.ngayTao < :truoc")
    List<EbookOrder> findPendingOlderThan(@Param("trangThai") EbookOrderStatus trangThai,
                                          @Param("truoc") LocalDateTime truoc);

    @Query("""
            select function('date', e.ngayThanhToan), coalesce(sum(e.gia), 0)
            from EbookOrder e
            where e.trangThai = :trangThai and e.ngayThanhToan between :from and :to
            group by function('date', e.ngayThanhToan)
            order by function('date', e.ngayThanhToan)
            """)
    List<Object[]> revenueByDay(@Param("trangThai") EbookOrderStatus trangThai,
                                @Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to);

    @Query("""
            select count(e) from EbookOrder e
            where e.trangThai = :trangThai and e.ngayThanhToan between :from and :to
            """)
    long countPaidBetween(@Param("trangThai") EbookOrderStatus trangThai,
                          @Param("from") LocalDateTime from,
                          @Param("to") LocalDateTime to);
}
