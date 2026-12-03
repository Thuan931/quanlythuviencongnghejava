package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByNguoiDungIdOrderByNgayTaoDesc(Long userId);

    Optional<CartItem> findByNguoiDungIdAndSachId(Long userId, Long bookId);

    long countByNguoiDungId(Long userId);

    void deleteByNguoiDungId(Long userId);

    void deleteBySachId(Long sachId);

    @Query("select coalesce(sum(c.soLuong), 0) from CartItem c where c.nguoiDung.id = :userId")
    int sumSoLuong(@Param("userId") Long userId);
}
