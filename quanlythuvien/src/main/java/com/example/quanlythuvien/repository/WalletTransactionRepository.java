package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.WalletTransaction;
import com.example.quanlythuvien.enums.WalletTxType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    Page<WalletTransaction> findByViNguoiDungIdOrderByNgayTaoDesc(Long userId, Pageable pageable);

    List<WalletTransaction> findTop10ByViNguoiDungIdOrderByNgayTaoDesc(Long userId);

    List<WalletTransaction> findTop50ByOrderByNgayTaoDesc();

    @Query("""
            select coalesce(sum(t.soTien), 0) from WalletTransaction t
            where t.loai = :loai and t.ngayTao between :from and :to
            """)
    BigDecimal sumByTypeAndPeriod(@Param("loai") WalletTxType loai,
                                  @Param("from") LocalDateTime from,
                                  @Param("to") LocalDateTime to);

    @Query("""
            select t.loai, coalesce(sum(t.soTien), 0) from WalletTransaction t
            where t.ngayTao between :from and :to
            group by t.loai
            """)
    List<Object[]> sumGroupByType(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
