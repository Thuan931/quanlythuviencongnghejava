package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.enums.BookStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    Optional<Book> findByMaSach(String maSach);

    boolean existsByMaSach(String maSach);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id = :id")
    Optional<Book> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.maSach = :maSach")
    Optional<Book> findByMaSachForUpdate(@Param("maSach") String maSach);

    @Query("select b from Book b left join fetch b.theLoai where b.id = :id")
    Optional<Book> findWithCategoryById(@Param("id") Long id);

    @Query("select b from Book b left join fetch b.theLoai order by b.id asc")
    List<Book> findAllWithCategory();

    @Query("""
            select b from Book b
            where b.trangThai = :trangThai
              and (:kw is null or lower(b.tenSach) like lower(concat('%', :kw, '%'))
                   or lower(b.tacGia) like lower(concat('%', :kw, '%'))
                   or lower(b.maSach) like lower(concat('%', :kw, '%')))
              and (:categoryId is null or b.theLoai.id = :categoryId)
              and (:chiEbook = false or b.coEbook = true)
            """)
    Page<Book> searchPublic(@Param("kw") String kw,
                            @Param("categoryId") Long categoryId,
                            @Param("chiEbook") boolean chiEbook,
                            @Param("trangThai") BookStatus trangThai,
                            Pageable pageable);

    @Query("""
            select b from Book b
            where (:kw is null or lower(b.tenSach) like lower(concat('%', :kw, '%'))
                   or lower(b.tacGia) like lower(concat('%', :kw, '%'))
                   or lower(b.maSach) like lower(concat('%', :kw, '%')))
              and (:categoryId is null or b.theLoai.id = :categoryId)
              and (:trangThai is null or b.trangThai = :trangThai)
              and (:chiEbook is null or b.coEbook = :chiEbook)
            """)
    Page<Book> searchAdmin(@Param("kw") String kw,
                           @Param("categoryId") Long categoryId,
                           @Param("trangThai") BookStatus trangThai,
                           @Param("chiEbook") Boolean chiEbook,
                           Pageable pageable);

    List<Book> findTop8ByTrangThaiOrderByNgayTaoDesc(BookStatus trangThai);

    List<Book> findTop8ByTrangThaiOrderByLuotThueDescDiemTrungBinhDesc(BookStatus trangThai);

    List<Book> findTop8ByTrangThaiAndCoEbookTrueOrderByNgayTaoDesc(BookStatus trangThai);

    List<Book> findByTrangThaiAndCoEbookTrueOrderByNgayTaoDesc(BookStatus trangThai);

    Page<Book> findByTrangThaiAndCoEbookTrue(BookStatus trangThai, Pageable pageable);

    List<Book> findTop6ByTheLoaiIdAndTrangThaiAndIdNotOrderByLuotThueDesc(Long theLoaiId, BookStatus trangThai, Long id);

    @Query("select b from Book b where b.trangThai = :trangThai order by b.luotXem desc")
    List<Book> findTrending(@Param("trangThai") BookStatus trangThai, Pageable pageable);

    long countByTrangThai(BookStatus trangThai);

    long countByCoEbookTrue();

    @Query("select coalesce(sum(b.soLuongTong), 0) from Book b")
    long sumSoLuongTong();

    @Query("select coalesce(sum(b.soLuongCon), 0) from Book b")
    long sumSoLuongCon();

    @Query("select coalesce(sum(b.giaBia * b.soLuongTong), 0) from Book b")
    java.math.BigDecimal sumGiaTriKho();

    @Query("select b from Book b where b.trangThai = :trangThai and b.soLuongCon <= :nguong order by b.soLuongCon asc")
    List<Book> findSapHet(@Param("trangThai") BookStatus trangThai, @Param("nguong") int nguong, Pageable pageable);
}
