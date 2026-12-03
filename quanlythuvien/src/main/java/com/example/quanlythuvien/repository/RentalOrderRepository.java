package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.RentalOrder;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RentalOrderRepository extends JpaRepository<RentalOrder, Long> {

    Optional<RentalOrder> findByMaDon(String maDon);

    Page<RentalOrder> findByNguoiDungIdOrderByNgayTaoDesc(Long userId, Pageable pageable);

    Page<RentalOrder> findByNguoiDungIdAndTrangThaiOrderByNgayTaoDesc(Long userId, OrderStatus trangThai, Pageable pageable);

    Page<RentalOrder> findAllByOrderByNgayTaoDesc(Pageable pageable);

    Page<RentalOrder> findByTrangThaiOrderByNgayTaoDesc(OrderStatus trangThai, Pageable pageable);

    @Query("""
            select o from RentalOrder o join o.nguoiDung u
            where (:kw is null or lower(o.maDon) like lower(concat('%', :kw, '%'))
                   or lower(u.hoTen) like lower(concat('%', :kw, '%'))
                   or u.soDienThoai like concat('%', :kw, '%'))
              and (:trangThai is null or o.trangThai = :trangThai)
              and (:thanhToan is null or o.trangThaiThanhToan = :thanhToan)
            """)
    Page<RentalOrder> searchAdmin(@Param("kw") String kw,
                                  @Param("trangThai") OrderStatus trangThai,
                                  @Param("thanhToan") PaymentStatus thanhToan,
                                  Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from RentalOrder o where o.id = :id")
    Optional<RentalOrder> findByIdForUpdate(@Param("id") Long id);

    @Query("select o from RentalOrder o where o.trangThai = :trangThai and o.ngayTao < :truoc")
    List<RentalOrder> findPendingOlderThan(@Param("trangThai") OrderStatus trangThai,
                                           @Param("truoc") LocalDateTime truoc);

    @Query("select o from RentalOrder o where o.trangThai = :trangThai and o.ngayHenTra < :now")
    List<RentalOrder> findOverdue(@Param("trangThai") OrderStatus trangThai,
                                  @Param("now") LocalDateTime now);

    long countByTrangThai(OrderStatus trangThai);

    long countByNguoiDungId(Long nguoiDungId);

    @Query("select o.trangThai, count(o) from RentalOrder o group by o.trangThai")
    List<Object[]> countGroupByTrangThai();

    @Query("""
            select coalesce(sum(o.tongTienThue), 0) from RentalOrder o
            where o.trangThaiThanhToan = :trangThai
              and o.ngayThanhToan between :from and :to
            """)
    BigDecimal sumRentalRevenue(@Param("trangThai") PaymentStatus trangThai,
                                @Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(o.phiPhat), 0) from RentalOrder o
            where o.ngayHoanTat between :from and :to
            """)
    BigDecimal sumPenaltyRevenue(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(o.tongTienCoc), 0) from RentalOrder o
            where o.nguoiDung.id = :userId
              and o.cocTrongVi = true
              and o.trangThai in :trangThais
            """)
    BigDecimal sumHeldDeposit(@Param("userId") Long userId,
                              @Param("trangThais") List<OrderStatus> trangThais);

    @Query("select o from RentalOrder o order by o.ngayTao desc")
    List<RentalOrder> findRecent(Pageable pageable);

    @Query("""
            select count(o) from RentalOrder o
            where o.nguoiDung.id = :userId and o.trangThai in :trangThais
            """)
    long countActiveByUser(@Param("userId") Long userId, @Param("trangThais") List<OrderStatus> trangThais);

    @Query("""
            select function('date', o.ngayThanhToan), coalesce(sum(o.tongTienThue), 0)
            from RentalOrder o
            where o.trangThaiThanhToan = :trangThai
              and o.ngayThanhToan between :from and :to
            group by function('date', o.ngayThanhToan)
            order by function('date', o.ngayThanhToan)
            """)
    List<Object[]> revenueByDay(@Param("trangThai") PaymentStatus trangThai,
                                @Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(o.tongTienThue), 0) from RentalOrder o
            where o.trangThaiThanhToan = :trangThai
            """)
    BigDecimal sumAllRentalRevenue(@Param("trangThai") PaymentStatus trangThai);

    @Query("""
            select o.nguoiDung.hoTen, o.nguoiDung.email, count(o), coalesce(sum(o.tongTienThue), 0)
            from RentalOrder o
            where o.trangThaiThanhToan = :trangThai and o.ngayThanhToan between :from and :to
            group by o.nguoiDung.id, o.nguoiDung.hoTen, o.nguoiDung.email
            order by sum(o.tongTienThue) desc
            """)
    List<Object[]> topCustomers(@Param("trangThai") PaymentStatus trangThai,
                                @Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to,
                                Pageable pageable);

    @Query("""
            select o from RentalOrder o
            where o.trangThai = :trangThai and o.ngayHenTra between :from and :to
            """)
    List<RentalOrder> findDueSoon(@Param("trangThai") OrderStatus trangThai,
                                  @Param("from") LocalDateTime from,
                                  @Param("to") LocalDateTime to);

    @Query("""
            select count(o) from RentalOrder o
            where o.trangThaiThanhToan = :trangThai and o.ngayThanhToan between :from and :to
            """)
    long countPaidBetween(@Param("trangThai") PaymentStatus trangThai,
                          @Param("from") LocalDateTime from,
                          @Param("to") LocalDateTime to);
}
