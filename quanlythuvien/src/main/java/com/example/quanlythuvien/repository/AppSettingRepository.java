package com.example.quanlythuvien.repository;

import com.example.quanlythuvien.entity.AppSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppSettingRepository extends JpaRepository<AppSetting, Long> {

    Optional<AppSetting> findByKhoa(String khoa);

    List<AppSetting> findAllByOrderByNhomAscThuTuAsc();

    List<AppSetting> findByNhomOrderByThuTuAsc(String nhom);
}
