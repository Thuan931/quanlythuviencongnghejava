package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.NetworkLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NetworkLogRepository extends JpaRepository<NetworkLog, Long> {

    Page<NetworkLog> findAllByOrderByNgayTaoDesc(Pageable pageable);

    List<NetworkLog> findTop50ByOrderByNgayTaoDesc();

    long countByThanhCongTrue();

    long countByThanhCongFalse();
}
