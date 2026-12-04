package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.Favorite;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.FavoriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final BookRepository bookRepository;

    public List<Favorite> list(User user) {
        return favoriteRepository.findByNguoiDungIdOrderByNgayTaoDesc(user.getId());
    }

    public boolean isFavorite(User user, Long bookId) {
        return user != null && favoriteRepository.existsByNguoiDungIdAndSachId(user.getId(), bookId);
    }

    @Transactional
    public boolean toggle(User user, Long bookId) {
        Favorite favorite = favoriteRepository.findByNguoiDungIdAndSachId(user.getId(), bookId).orElse(null);
        if (favorite != null) {
            favoriteRepository.delete(favorite);
            return false;
        }
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách."));
        Favorite created = new Favorite();
        created.setNguoiDung(user);
        created.setSach(book);
        favoriteRepository.save(created);
        return true;
    }

    public long countForBook(Long bookId) {
        return favoriteRepository.countBySachId(bookId);
    }
}
