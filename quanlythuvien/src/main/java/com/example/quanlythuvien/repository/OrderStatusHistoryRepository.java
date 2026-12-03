package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {

    List<OrderStatusHistory> findByDonThueIdOrderByNgayTaoAsc(Long donThueId);
}
