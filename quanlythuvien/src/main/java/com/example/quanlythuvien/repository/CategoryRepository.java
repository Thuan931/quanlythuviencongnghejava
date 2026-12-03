package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByThuTuAscTenTheLoaiAsc();

    Optional<Category> findByTenTheLoaiIgnoreCase(String tenTheLoai);

    boolean existsByTenTheLoaiIgnoreCase(String tenTheLoai);
}
