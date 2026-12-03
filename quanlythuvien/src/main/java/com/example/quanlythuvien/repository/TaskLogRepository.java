package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.TaskLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskLogRepository extends JpaRepository<TaskLog, Long> {

    List<TaskLog> findTop100ByOrderByNgayTaoDesc();

    Page<TaskLog> findAllByOrderByNgayTaoDesc(Pageable pageable);

    long countByTrangThai(String trangThai);
}
