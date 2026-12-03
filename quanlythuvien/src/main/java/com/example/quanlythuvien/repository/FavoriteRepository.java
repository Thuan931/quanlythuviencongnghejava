package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    List<Favorite> findByNguoiDungIdOrderByNgayTaoDesc(Long userId);

    Optional<Favorite> findByNguoiDungIdAndSachId(Long userId, Long sachId);

    boolean existsByNguoiDungIdAndSachId(Long userId, Long sachId);

    long countBySachId(Long sachId);

    void deleteBySachId(Long sachId);

    long countByNguoiDungId(Long nguoiDungId);
}
