package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.EbookAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EbookAccessRepository extends JpaRepository<EbookAccess, Long> {

    Optional<EbookAccess> findByNguoiDungIdAndSachId(Long userId, Long bookId);

    boolean existsByNguoiDungIdAndSachId(Long userId, Long bookId);

    List<EbookAccess> findByNguoiDungIdOrderByLanDocCuoiDesc(Long userId);

    long countByNguoiDungId(Long userId);

    long countBySachId(Long sachId);

    void deleteBySachId(Long sachId);

    @Query("select e from EbookAccess e join fetch e.sach where e.nguoiDung.id = :userId order by e.lanDocCuoi desc")
    List<EbookAccess> findShelf(@Param("userId") Long userId);

    @Query("select count(e) from EbookAccess e")
    long countAllAccess();
}
