package com.example.quanlythuvien.dto;

import com.example.quanlythuvien.entity.User;

public record DemoAccount(User nguoiDung, String matKhau) {
    public User getUser() {
        return nguoiDung;
    }

    public String getPassword() {
        return matKhau;
    }
}
