package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.CategoryForm;
import com.example.quanlythuvien.entity.Category;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<Category> findAll() {
        return categoryRepository.findAllByOrderByThuTuAscTenTheLoaiAsc();
    }

    public Category get(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thể loại."));
    }

    @Transactional
    public Category save(CategoryForm form) {
        Category category = form.getId() == null ? new Category()
                : categoryRepository.findById(form.getId())
                .orElseThrow(() -> new BusinessException("Không tìm thấy thể loại cần cập nhật."));
        String name = form.getTenTheLoai() == null ? "" : form.getTenTheLoai().trim();
        if (name.isBlank()) {
            throw new BusinessException("Tên thể loại không được để trống.");
        }
        categoryRepository.findByTenTheLoaiIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(category.getId())) {
                throw new BusinessException("Thể loại \"" + name + "\" đã tồn tại.");
            }
        });
        category.setTenTheLoai(name);
        category.setMoTa(form.getMoTa());
        category.setIcon(form.getIcon() == null || form.getIcon().isBlank() ? "bi-book" : form.getIcon().trim());
        category.setThuTu(form.getThuTu());
        return categoryRepository.save(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = get(id);
        if (!category.getSach().isEmpty()) {
            throw new BusinessException("Thể loại này còn sách, không thể xóa. Hãy chuyển sách sang thể loại khác trước.");
        }
        categoryRepository.delete(category);
    }

    public CategoryForm toForm(Category category) {
        CategoryForm form = new CategoryForm();
        form.setId(category.getId());
        form.setTenTheLoai(category.getTenTheLoai());
        form.setMoTa(category.getMoTa());
        form.setIcon(category.getIcon());
        form.setThuTu(category.getThuTu());
        return form;
    }

    public long count() {
        return categoryRepository.count();
    }
}
