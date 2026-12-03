package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByNguoiDungId(Long nguoiDungId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.nguoiDung.id = :userId")
    Optional<Wallet> findByNguoiDungIdForUpdate(@Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.id = :id")
    Optional<Wallet> findByIdForUpdate(@Param("id") Long id);

    @Query("select coalesce(sum(w.soDu), 0) from Wallet w")
    BigDecimal sumSoDu();

    @Query("select coalesce(sum(w.tongNap), 0) from Wallet w")
    BigDecimal sumTongNap();

    @Query("select coalesce(sum(w.tongRut), 0) from Wallet w")
    BigDecimal sumTongRut();
}
