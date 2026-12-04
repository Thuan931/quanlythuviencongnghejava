package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.AppSetting;
import com.example.quanlythuvien.repository.AppSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SettingService {

    private final AppSettingRepository settingRepository;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private volatile boolean loaded = false;

    public void reload() {
        cache.clear();
        for (AppSetting setting : settingRepository.findAll()) {
            cache.put(setting.getKhoa(), setting.getGiaTri());
        }
        loaded = true;
    }

    private void ensureLoaded() {
        if (!loaded) {
            synchronized (this) {
                if (!loaded) {
                    reload();
                }
            }
        }
    }

    public String get(String key, String defaultValue) {
        ensureLoaded();
        String value = cache.get(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public String get(String key) {
        return get(key, "");
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    public long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(get(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    public BigDecimal getDecimal(String key, String defaultValue) {
        try {
            return new BigDecimal(get(key, defaultValue).trim());
        } catch (NumberFormatException ex) {
            return new BigDecimal(defaultValue);
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key, String.valueOf(defaultValue)).trim().toLowerCase();
        return value.equals("true") || value.equals("1") || value.equals("yes") || value.equals("có");
    }

    public List<AppSetting> getAll() {
        return settingRepository.findAllByOrderByNhomAscThuTuAsc();
    }

    public Map<String, List<AppSetting>> getGrouped() {
        Map<String, List<AppSetting>> grouped = new LinkedHashMap<>();
        for (AppSetting setting : getAll()) {
            grouped.computeIfAbsent(setting.getNhom() == null ? "Khác" : setting.getNhom(), key -> new ArrayList<>())
                    .add(setting);
        }
        return grouped;
    }

    public Map<String, String> asMap() {
        ensureLoaded();
        return new LinkedHashMap<>(cache);
    }

    public Optional<AppSetting> find(String key) {
        return settingRepository.findByKhoa(key);
    }

    @Transactional
    public void update(String key, String value) {
        AppSetting setting = settingRepository.findByKhoa(key)
                .orElseGet(() -> {
                    AppSetting created = new AppSetting();
                    created.setKhoa(key);
                    created.setNhom("Khác");
                    created.setKieu("text");
                    return created;
                });
        setting.setGiaTri(value == null ? "" : value.trim());
        settingRepository.save(setting);
        cache.put(key, setting.getGiaTri());
    }

    @Transactional
    public void updateAll(Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            update(entry.getKey(), entry.getValue());
        }
        loaded = false;
    }
}
