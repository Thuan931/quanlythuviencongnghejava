package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.TaskLog;
import com.example.quanlythuvien.repository.TaskLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TaskLogService {

    private final TaskLogRepository taskLogRepository;

    public void log(String tenTacVu, String thongDiep, long thoiGianXuLy, boolean thanhCong) {
        TaskLog log = new TaskLog();
        log.setTenTacVu(tenTacVu);
        log.setTenLuong(Thread.currentThread().getName());
        log.setThongDiep(thongDiep);
        log.setThoiGianXuLy(thoiGianXuLy);
        log.setTrangThai(thanhCong ? "THANH_CONG" : "THAT_BAI");
        taskLogRepository.save(log);
    }
}
