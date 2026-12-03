package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Page<Review> findBySachIdAndHienThiTrueOrderByNgayTaoDesc(Long sachId, Pageable pageable);

    List<Review> findBySachIdAndHienThiTrueOrderByNgayTaoDesc(Long sachId);

    Optional<Review> findByNguoiDungIdAndSachId(Long userId, Long sachId);

    Page<Review> findAllByOrderByNgayTaoDesc(Pageable pageable);

    Page<Review> findByHienThiOrderByNgayTaoDesc(boolean hienThi, Pageable pageable);

    @Query("select avg(r.soSao) from Review r where r.sach.id = :sachId and r.hienThi = true")
    Double avgSao(@Param("sachId") Long sachId);

    long countBySachIdAndHienThiTrue(Long sachId);

    void deleteBySachId(Long sachId);

    long countByHienThiTrue();

    long countByHienThiFalse();

    @Query("select r from Review r join fetch r.nguoiDung join fetch r.sach order by r.ngayTao desc")
    List<Review> findRecent(Pageable pageable);
}
