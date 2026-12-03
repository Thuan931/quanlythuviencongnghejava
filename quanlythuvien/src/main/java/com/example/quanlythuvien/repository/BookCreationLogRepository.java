package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.BookCreationLog;
import com.example.quanlythuvien.enums.BookCreationMethod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookCreationLogRepository extends JpaRepository<BookCreationLog, Long> {

    @Query("SELECT l FROM BookCreationLog l WHERE " +
            "(:kw IS NULL OR LOWER(l.maSach) LIKE LOWER(CONCAT('%', :kw, '%')) " +
            "OR LOWER(l.tenSach) LIKE LOWER(CONCAT('%', :kw, '%')) " +
            "OR LOWER(l.nguoiTaoTen) LIKE LOWER(CONCAT('%', :kw, '%')) " +
            "OR LOWER(l.nguoiTaoEmail) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
            "AND (:method IS NULL OR l.cachTao = :method)")
    Page<BookCreationLog> search(@Param("kw") String kw,
                                 @Param("method") BookCreationMethod method,
                                 Pageable pageable);
}
