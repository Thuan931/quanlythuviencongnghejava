package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByVaiTro(Role vaiTro);

    List<User> findByVaiTro(Role vaiTro);

    @Query("""
            select u from User u
            where (:kw is null or lower(u.hoTen) like lower(concat('%', :kw, '%'))
                   or lower(u.email) like lower(concat('%', :kw, '%'))
                   or u.soDienThoai like concat('%', :kw, '%'))
              and (:vaiTro is null or u.vaiTro = :vaiTro)
            """)
    Page<User> search(@Param("kw") String kw, @Param("vaiTro") Role vaiTro, Pageable pageable);

    @Query("select u from User u where u.vaiTro in :vaiTro order by u.ngayTao asc")
    List<User> findByVaiTroIn(@Param("vaiTro") List<Role> vaiTro);

    @Query("select count(u) from User u where u.vaiTro = :vaiTro and u.ngayTao >= :from")
    long countNewUsers(@Param("vaiTro") Role vaiTro, @Param("from") java.time.LocalDateTime from);
}
