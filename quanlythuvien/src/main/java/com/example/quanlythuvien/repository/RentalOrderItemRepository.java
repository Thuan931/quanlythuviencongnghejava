package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.RentalOrderItem;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.PaymentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface RentalOrderItemRepository extends JpaRepository<RentalOrderItem, Long> {

    List<RentalOrderItem> findByDonThueId(Long donThueId);

    long countBySachId(Long sachId);

    @Query("""
            select i.sach, sum(i.soLuong) from RentalOrderItem i
            where i.donThue.trangThaiThanhToan = :trangThai
            group by i.sach
            order by sum(i.soLuong) desc
            """)
    List<Object[]> topBooks(@Param("trangThai") PaymentStatus trangThai, Pageable pageable);

    @Query("""
            select i.sach.theLoai.tenTheLoai, sum(i.soLuong) from RentalOrderItem i
            where i.donThue.trangThaiThanhToan = :trangThai
            group by i.sach.theLoai.tenTheLoai
            order by sum(i.soLuong) desc
            """)
    List<Object[]> topCategories(@Param("trangThai") PaymentStatus trangThai);

    @Query("""
            select coalesce(sum(i.phiHuHong), 0) from RentalOrderItem i
            where i.donThue.id = :orderId
            """)
    BigDecimal sumPhiHuHongByOrder(@Param("orderId") Long orderId);

    @Query("""
            select count(i) from RentalOrderItem i
            where i.donThue.nguoiDung.id = :userId
              and i.sach.id = :sachId
              and i.donThue.trangThai in :statuses
            """)
    long countReceivedByUserAndBook(@Param("userId") Long userId,
                                    @Param("sachId") Long sachId,
                                    @Param("statuses") List<OrderStatus> statuses);

    @Query("""
            select i.sach.theLoai.tenTheLoai, coalesce(sum(i.phiThue), 0), coalesce(sum(i.soLuong), 0)
            from RentalOrderItem i
            where i.donThue.trangThaiThanhToan = :trangThai
              and i.donThue.ngayThanhToan between :from and :to
            group by i.sach.theLoai.tenTheLoai
            order by sum(i.phiThue) desc
            """)
    List<Object[]> revenueByCategory(@Param("trangThai") PaymentStatus trangThai,
                                     @Param("from") java.time.LocalDateTime from,
                                     @Param("to") java.time.LocalDateTime to);
}
